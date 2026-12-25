package com.permittracker.api;

import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.Note;
import com.permittracker.domain.PermitApplication;
import com.permittracker.domain.StatusChange;
import com.permittracker.service.ApplicationService;
import com.permittracker.service.CurrentUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Turns HTTP requests into calls to the service, and the results into JSON. */
@RestController
@RequestMapping("/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> create(
            @Valid @RequestBody CreateApplicationRequest request, Authentication login) {
        PermitApplication application =
                service.create(request.applicantName(), request.type(), currentUser(login));
        return ResponseEntity
                .created(URI.create("/applications/" + application.id()))
                .body(ApplicationResponse.from(application));
    }

    /** Staff only (see SecurityConfig). Add ?status=SUBMITTED to filter. */
    @GetMapping
    public List<ApplicationResponse> list(@RequestParam(name = "status", required = false) ApplicationStatus status) {
        List<PermitApplication> found = status == null ? service.findAll() : service.findByStatus(status);
        return found.stream().map(ApplicationResponse::from).toList();
    }

    @GetMapping("/mine")
    public List<ApplicationResponse> mine(Authentication login) {
        List<PermitApplication> found = service.findMine(currentUser(login));
        return found.stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    /** Staff only. The clerks' to-do list, longest wait first. */
    @GetMapping("/waiting")
    public List<ApplicationResponse> waiting() {
        return service.findWaiting().stream().map(ApplicationResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(@PathVariable("id") UUID id, Authentication login) {
        return ApplicationResponse.from(service.find(id, currentUser(login)));
    }

    @GetMapping("/{id}/history")
    public List<StatusChange> history(@PathVariable("id") UUID id, Authentication login) {
        return service.find(id, currentUser(login)).history();
    }

    /** The moves this person can make right now. The web page shows one button for each. */
    @GetMapping("/{id}/moves")
    public List<ApplicationStatus> moves(@PathVariable("id") UUID id, Authentication login) {
        return service.allowedMoves(id, currentUser(login));
    }

    @PatchMapping("/{id}/status")
    public ApplicationResponse changeStatus(
            @PathVariable("id") UUID id, @Valid @RequestBody ChangeStatusRequest request, Authentication login) {
        return ApplicationResponse.from(service.changeStatus(id, request.status(), currentUser(login)));
    }

    /** The owner and staff can read notes. Only staff can add them. */
    @GetMapping("/{id}/notes")
    public List<Note> notes(@PathVariable("id") UUID id, Authentication login) {
        return service.find(id, currentUser(login)).notes();
    }

    @PostMapping("/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public Note addNote(
            @PathVariable("id") UUID id, @Valid @RequestBody AddNoteRequest request, Authentication login) {
        return service.addNote(id, request.text(), currentUser(login));
    }

    static CurrentUser currentUser(Authentication login) {
        boolean staff = login.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_STAFF".equals(authority.getAuthority()));
        return new CurrentUser(login.getName(), staff);
    }
}
