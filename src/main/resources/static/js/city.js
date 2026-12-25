/**
 * The 3D blueprint. Every application is one building, and its status decides how much
 * of it is built: a draft is only an outline, an approved one is finished with lights on.
 */
import {
  AmbientLight, BoxGeometry, BufferGeometry, CanvasTexture, Color, ConeGeometry, DirectionalLight, DoubleSide,
  EdgesGeometry, Float32BufferAttribute, Group, LineBasicMaterial, LineSegments, Mesh, MeshBasicMaterial,
  MeshLambertMaterial, OrthographicCamera, Plane, PlaneGeometry, Raycaster, RepeatWrapping, RingGeometry, Scene,
  SRGBColorSpace, Vector2, Vector3, WebGLRenderer,
} from './vendor/three.js';
import { calm } from './dom.js';

const STAGE = {
  DRAFT:      { built: 0,    solid: 0xdfe8ff, line: 0xa9c0ff, opacity: .75 },
  SUBMITTED:  { built: .16,  solid: 0xdfe8ff, line: 0xdbe6ff, opacity: .95 },
  IN_REVIEW:  { built: .55,  solid: 0xdfe8ff, line: 0xdbe6ff, opacity: .95, crane: true },
  NEEDS_INFO: { built: .55,  solid: 0xffc46b, line: 0xffd9a0, opacity: 1 },
  APPROVED:   { built: 1.02, solid: 0xffffff, line: 0xffffff, opacity: .35, lit: true },
  DENIED:     { built: 0,    solid: 0xff8d84, line: 0xff9d95, opacity: .3, crossed: true },
  WITHDRAWN:  { built: 0,    solid: 0xa9c0ff, line: 0x8fa9ee, opacity: .22, crossed: true },
};
const PLOT = 2.1;
const ease = t => 1 - (1 - t) ** 3;

export class City {
  /** Throws if the browser has no WebGL. The page works without the city. */
  constructor(box, { onHover = () => {}, onPick = () => {} } = {}) {
    this.box = box;
    this.onHover = onHover;
    this.onPick = onPick;
    this.buildings = new Map();
    this.pad = { top: 30, right: 30, bottom: 30, left: 30 };
    this.turning = false;
    this.yaw = 0; this.lean = 0; this.leanTo = 0; this.dragged = 0;

    this.renderer = new WebGLRenderer({ antialias: true, alpha: true });
    this.renderer.localClippingEnabled = true;
    this.renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
    box.append(this.renderer.domElement);

    this.scene = new Scene();
    this.root = new Group();
    this.scene.add(this.root, new AmbientLight(0xbfd0ff, 1.7));
    const sun = new DirectionalLight(0xffffff, 2.3);
    sun.position.set(-3, 6, 5);
    this.scene.add(sun);
    this.camera = new OrthographicCamera();
    this.windows = [windowTexture(false), windowTexture(true)];

    this.listen();
    this.last = performance.now();
    this.renderer.setAnimationLoop(now => this.frame(now));
  }

  /** Shows these applications. New ones appear, changed ones build up or down. */
  show(applications) {
    const ids = new Set(applications.map(a => a.id));
    for (const [id, building] of this.buildings) {
      if (!ids.has(id)) { this.root.remove(building.group); building.free(); this.buildings.delete(id); }
    }
    const columns = Math.max(3, Math.ceil(Math.sqrt(applications.length * (this.wide ? 3 : 1.6))));
    const rows = Math.ceil(applications.length / columns);
    this.size = { x: Math.min(columns, Math.max(applications.length, 1)) * PLOT, z: Math.max(rows, 1) * PLOT };
    applications.forEach((application, i) => {
      let building = this.buildings.get(application.id);
      if (!building) {
        building = new Building(application, this.windows);
        this.buildings.set(application.id, building);
        this.root.add(building.group);
      }
      building.group.position.set(
        (i % columns + .5) * PLOT - this.size.x / 2, 0, (Math.floor(i / columns) + .5) * PLOT - this.size.z / 2);
      building.setStatus(application.status);
    });
    this.tallest = Math.max(2, ...[...this.buildings.values()].map(building => building.height));
    this.drawGround();
  }

  light(id) { for (const [key, building] of this.buildings) building.hover = key === id; }
  pick(id) { for (const [key, building] of this.buildings) building.picked = key === id; }

  /** A ring spreads out from the building. Used when a permit gets approved. */
  celebrate(id) {
    const building = this.buildings.get(id);
    if (!building || calm.matches) return;
    const ring = new Mesh(new RingGeometry(.92, 1, 64), new MeshBasicMaterial({ color: 0xff7a1a, transparent: true, side: DoubleSide }));
    ring.rotation.x = -Math.PI / 2;
    ring.position.copy(building.group.position).setY(.03);
    this.root.add(ring);
    this.ring = { mesh: ring, start: performance.now() };
  }

  drawGround() {
    if (this.ground) { this.root.remove(this.ground); this.ground.geometry.dispose(); this.ground.material.dispose(); }
    const points = [], colors = [];
    const reachX = this.size.x / 2 + 9, reachZ = this.size.z / 2 + 9, step = PLOT / 2;
    const color = (x, z) => {
      const out = Math.max(Math.abs(x) - this.size.x / 2, Math.abs(z) - this.size.z / 2, 0);
      const strength = Math.max(0, 1 - out / 8) * .34;
      colors.push(.72, .82, 1, strength);
    };
    const line = (x1, z1, x2, z2) => { points.push(x1, 0, z1, x2, 0, z2); color(x1, z1); color(x2, z2); };
    const startX = -this.size.x / 2 - step * 8, startZ = -this.size.z / 2 - step * 8;
    for (let x = startX; x <= reachX; x += step) for (let z = startZ; z < reachZ; z += step) line(x, z, x, z + step);
    for (let z = startZ; z <= reachZ; z += step) for (let x = startX; x < reachX; x += step) line(x, z, x + step, z);
    const geometry = lines(points);
    geometry.setAttribute('color', new Float32BufferAttribute(colors, 4));
    this.ground = new LineSegments(geometry, new LineBasicMaterial({ vertexColors: true, transparent: true, depthWrite: false }));
    this.root.add(this.ground);
  }

  listen() {
    const canvas = this.renderer.domElement;
    const ray = new Raycaster(), spot = new Vector2();
    let down = null;
    const find = event => {
      const r = canvas.getBoundingClientRect();
      spot.set((event.clientX - r.left) / r.width * 2 - 1, 1 - (event.clientY - r.top) / r.height * 2);
      ray.setFromCamera(spot, this.camera);
      return ray.intersectObjects([...this.buildings.values()].map(b => b.target))[0]?.object.userData.id ?? null;
    };
    canvas.addEventListener('pointermove', event => {
      if (down) {
        this.dragged += (event.clientX - down.x) * .006;
        down.moved += Math.abs(event.clientX - down.x);
        down.x = event.clientX;
        return;
      }
      const r = canvas.getBoundingClientRect();
      this.leanTo = ((event.clientX - r.left) / r.width - .5) * .16;
      const id = find(event);
      this.light(id);
      canvas.style.cursor = id ? 'pointer' : 'grab';
      this.onHover(id, event);
    });
    canvas.addEventListener('pointerdown', event => {
      down = { x: event.clientX, moved: 0 };
      canvas.setPointerCapture(event.pointerId);
    });
    canvas.addEventListener('pointerup', event => {
      if (down && down.moved < 5) { const id = find(event); if (id) this.onPick(id); }
      down = null;
    });
    canvas.addEventListener('pointercancel', () => { down = null; });
    canvas.addEventListener('pointerleave', () => { this.leanTo = 0; this.light(null); this.onHover(null); });
    canvas.style.touchAction = 'pan-y';

    new ResizeObserver(() => this.resize()).observe(this.box);
    new IntersectionObserver(([entry]) => { this.seen = entry.isIntersecting; }).observe(this.box);
    this.seen = true;
    this.resize();
  }

  resize() {
    this.w = this.box.clientWidth; this.h = this.box.clientHeight;
    if (this.w && this.h) this.renderer.setSize(this.w, this.h);
  }

  /** Points the camera so the whole city fits inside the padding. */
  aim(yaw) {
    const tilt = this.wide ? .42 : .56;
    const from = new Vector3(Math.sin(yaw) * Math.cos(tilt), Math.sin(tilt), Math.cos(yaw) * Math.cos(tilt));
    this.camera.position.copy(from).multiplyScalar(60);
    this.camera.lookAt(0, 0, 0);
    this.camera.updateMatrixWorld();
    let x1 = Infinity, x2 = -Infinity, y1 = Infinity, y2 = -Infinity;
    const corner = new Vector3();
    for (const x of [-1, 1]) for (const y of [0, this.tallest]) for (const z of [-1, 1]) {
      corner.set(x * this.size.x / 2, y, z * this.size.z / 2).applyMatrix4(this.camera.matrixWorldInverse);
      x1 = Math.min(x1, corner.x); x2 = Math.max(x2, corner.x);
      y1 = Math.min(y1, corner.y); y2 = Math.max(y2, corner.y);
    }
    const { top, right, bottom, left } = this.pad;
    const roomX = Math.max(60, this.w - left - right), roomY = Math.max(60, this.h - top - bottom);
    const perPixel = Math.max((x2 - x1) / roomX, (y2 - y1) / roomY, .008);
    const middleX = (x1 + x2) / 2 - (left - right) / 2 * perPixel;
    const middleY = (y1 + y2) / 2 + (top - bottom) / 2 * perPixel;
    this.camera.left = middleX - this.w / 2 * perPixel;
    this.camera.right = middleX + this.w / 2 * perPixel;
    this.camera.top = middleY + this.h / 2 * perPixel;
    this.camera.bottom = middleY - this.h / 2 * perPixel;
    this.camera.near = 1; this.camera.far = 140;
    this.camera.updateProjectionMatrix();
  }

  frame(now) {
    const seconds = Math.min(.05, (now - this.last) / 1000);
    this.last = now;
    if (!this.seen || !this.w || !this.h || !this.size) return;
    if (this.turning && !calm.matches) this.yaw += seconds * .07;
    this.lean += (this.leanTo - this.lean) * Math.min(1, seconds * 4);
    this.aim((this.wide ? .3 : .7) + this.yaw + this.dragged * -1 + (calm.matches ? 0 : this.lean));
    for (const building of this.buildings.values()) building.update(seconds);
    if (this.ring) {
      const t = (now - this.ring.start) / 1300;
      if (t >= 1) { this.root.remove(this.ring.mesh); this.ring.mesh.geometry.dispose(); this.ring = null; }
      else if (t > 0) {
        this.ring.mesh.scale.setScalar(.6 + ease(t) * 5);
        this.ring.mesh.material.opacity = 1 - t;
      }
    }
    this.renderer.render(this.scene, this.camera);
  }
}

class Building {
  constructor({ id, type }, windows) {
    const random = randomFrom(id);
    this.group = new Group();
    this.windows = windows;
    this.cut = new Plane(new Vector3(0, -1, 0), 0);      // hides everything above the built height
    this.built = 0;
    this.solidMaterials = [];

    const parts = SHAPES[type](random);
    this.height = parts.height;
    this.outline = new Group();
    this.outlineMaterial = new LineBasicMaterial({ transparent: true, depthWrite: false });
    this.edgeMaterial = new LineBasicMaterial({ color: 0x2a52cf, clippingPlanes: [this.cut] });
    for (const { geometry, y = 0, x = 0, z = 0, windowed, color } of parts.solids) {
      const plain = this.material(color);
      const mesh = new Mesh(geometry, windowed
        ? [this.material(color, true), this.material(color, true), plain, plain, this.material(color, true), this.material(color, true)]
        : plain);
      const edges = new EdgesGeometry(geometry, 20);
      const wire = new LineSegments(edges, this.outlineMaterial);
      const edge = new LineSegments(edges, this.edgeMaterial);
      for (const part of [mesh, wire, edge]) part.position.set(x, y, z);
      this.group.add(mesh, edge);
      this.outline.add(wire);
    }
    this.group.add(this.outline);

    const h = PLOT * .42;
    this.plotMaterial = new LineBasicMaterial({ transparent: true, depthWrite: false });
    this.group.add(new LineSegments(lines([-h, .01, -h, h, .01, -h, h, .01, -h, h, .01, h, h, .01, h, -h, .01, h, -h, .01, h, -h, .01, -h]), this.plotMaterial));
    this.cross = new LineSegments(lines([-h, .02, -h, h, .02, h, h, .02, -h, -h, .02, h]), new LineBasicMaterial({ color: 0xff9d95, transparent: true }));
    this.group.add(this.cross);

    this.crane = makeCrane(this.height + .7);
    this.crane.position.set(-h * .92, 0, -h * .92);
    this.group.add(this.crane);

    // An invisible box that catches the mouse, so thin outlines are easy to hit.
    this.target = new Mesh(new BoxGeometry(h * 2, this.height, h * 2), new MeshBasicMaterial({ visible: false }));
    this.target.position.y = this.height / 2;
    this.target.userData.id = id;
    this.group.add(this.target);

    this.floor = new Mesh(new PlaneGeometry(h * 2, h * 2), new MeshBasicMaterial({ color: 0xff7a1a, transparent: true, opacity: 0, depthWrite: false }));
    this.floor.rotation.x = -Math.PI / 2;
    this.floor.position.y = .005;
    this.group.add(this.floor);
  }

  material(color, windowed = false) {
    const material = new MeshLambertMaterial({ side: DoubleSide, clippingPlanes: [this.cut] });
    this.solidMaterials.push({ material, color, windowed });
    return material;
  }

  setStatus(status) {
    if (status === this.status) return;
    const first = !this.status;
    this.status = status;
    const stage = STAGE[status];
    this.goal = stage.built;
    if (calm.matches) this.built = this.goal;
    this.speed = first ? 1.1 : .6;
    for (const { material, color, windowed } of this.solidMaterials) {
      material.color = new Color(color ? 0xff5a00 : stage.solid);
      material.map = windowed ? this.windows[stage.lit ? 1 : 0] : null;
      // A little glow of its own, or the blue light would turn orange into pink.
      material.emissive = new Color(color ? 0x6b2800 : stage.lit ? 0x3a4a78 : 0x000000);
      material.needsUpdate = true;
    }
    this.outlineMaterial.color.set(stage.line);
    this.plotMaterial.color.set(stage.line);
    this.restOpacity = stage.opacity;
    this.cross.visible = Boolean(stage.crossed);
    this.cross.material.color.set(stage.line);
    this.crane.visible = Boolean(stage.crane);
  }

  update(seconds) {
    const step = seconds * this.speed;
    this.built += Math.max(-step, Math.min(step, this.goal - this.built));
    this.cut.constant = this.built <= 0 ? -1 : this.built * this.height;
    const raised = this.hover || this.picked ? 1 : 0;
    this.floor.material.opacity += ((this.picked ? .75 : raised * .45) - this.floor.material.opacity) * Math.min(1, seconds * 12);
    this.outlineMaterial.opacity += (Math.max(this.restOpacity, raised) - this.outlineMaterial.opacity) * Math.min(1, seconds * 12);
    this.plotMaterial.opacity = this.outlineMaterial.opacity;
    if (!calm.matches) this.crane.userData.arm.rotation.y += seconds * .5;
  }

  free() {
    this.group.traverse(node => {
      node.geometry?.dispose();
      for (const material of [node.material].flat()) material?.dispose();
    });
  }
}

const box = (w, h, d) => new BoxGeometry(w, h, d).translate(0, h / 2, 0);

/** Repeats the window picture once per window instead of stretching it over the wall. */
function tower(w, h, d) {
  const geometry = box(w, h, d), uv = geometry.attributes.uv;
  for (let i = 0; i < uv.count; i++) {
    const across = i < 8 ? d : w;
    uv.setXY(i, uv.getX(i) * Math.round(across / .27) / 4, uv.getY(i) * Math.round(h / .27) / 4);
  }
  return geometry;
}

const SHAPES = {
  BUILDING_PERMIT(random) {
    const w = 1 + random() * .3, d = 1 + random() * .3, h = 1.7 + random() * 1.3;
    const top = random() > .35 ? .5 + random() * .5 : 0;
    const solids = [{ geometry: tower(w, h, d), windowed: true }];
    if (top) solids.push({ geometry: tower(w * .62, top, d * .62), y: h, windowed: true });
    return { solids, height: h + top };
  },
  BUSINESS_LICENSE(random) {
    const w = 1.4, h = .8 + random() * .25;
    return { height: h + .32, solids: [
      { geometry: tower(w, h, 1), z: -.12, windowed: true },
      { geometry: box(w + .1, .1, .42), y: h * .62, z: .5, color: 0xff7a1a },
      { geometry: box(w * .6, .3, .08), y: h, z: .3, color: 0xff7a1a },
    ] };
  },
  EVENT_PERMIT() {
    return { height: 1.65, solids: [
      { geometry: box(1.25, .45, 1.25) },
      { geometry: new ConeGeometry(1.02, .95, 4).rotateY(Math.PI / 4).translate(0, .475, 0), y: .45, color: 0xff7a1a },
      { geometry: box(.03, .25, .03), y: 1.4 },
    ] };
  },
};

function makeCrane(height) {
  const crane = new Group(), arm = new Group();
  const material = new LineBasicMaterial({ color: 0xffa15c });
  const mast = [];
  for (let y = 0; y < height - .01; y += .3) {
    const next = Math.min(height, y + .3);
    mast.push(-.05, y, 0, -.05, next, 0, .05, y, 0, .05, next, 0, -.05, y, 0, .05, next, 0);
  }
  crane.add(new LineSegments(lines(mast), material));
  arm.position.y = height;
  arm.add(new LineSegments(lines([
    -.45, 0, 0, 1.35, 0, 0, 0, .28, 0, 1.35, 0, 0, 0, .28, 0, -.45, 0, 0, 0, 0, 0, 0, .28, 0, 1.05, 0, 0, 1.05, -.55, 0,
  ]), material));
  crane.add(arm);
  crane.userData.arm = arm;
  return crane;
}

function lines(points) {
  return new BufferGeometry().setAttribute('position', new Float32BufferAttribute(points, 3));
}

function windowTexture(lit) {
  const canvas = document.createElement('canvas');
  canvas.width = canvas.height = 128;
  const pen = canvas.getContext('2d');
  pen.fillStyle = '#fff';
  pen.fillRect(0, 0, 128, 128);
  for (let i = 0; i < 16; i++) {
    pen.fillStyle = lit ? (i * 7 % 5 < 3 ? '#ff8a2b' : '#7f97dc') : '#9db3ee';
    pen.fillRect((i % 4) * 32 + 8, Math.floor(i / 4) * 32 + 7, 16, 19);
  }
  const texture = new CanvasTexture(canvas);
  texture.wrapS = texture.wrapT = RepeatWrapping;
  texture.colorSpace = SRGBColorSpace;
  texture.anisotropy = 4;
  return texture;
}

/** The same id always gives the same numbers, so a building never changes shape. */
function randomFrom(text) {
  let seed = 7;
  for (const letter of text) seed = (seed * 31 + letter.charCodeAt(0)) >>> 0;
  return () => {
    seed = (seed * 1664525 + 1013904223) >>> 0;
    return seed / 4294967296;
  };
}
