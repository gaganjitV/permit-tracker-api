# Week 1: Java refresh

The tests are written and most of them fail. Make them pass one day at a time, in order,
because later days use earlier ones. Search the code for `TODO Day 1` to find where to start.

| Day | File | Java you practice | Run |
| --- | --- | --- | --- |
| 1 | `ApplicationStatus` | enums with methods, switch expressions | `mvn test -Dtest='Day1*'` |
| 2 | `Applicant` | records, validation, exceptions | `mvn test -Dtest='Day2*'` |
| 3 | `PermitApplication` | classes, encapsulation, `List`, `Optional` | `mvn test -Dtest='Day3*'` |
| 4 | `InMemoryApplicationRepository` | interfaces, `Map` | `mvn test -Dtest='Day4*'` |
| 5 | `ApplicationReport` | streams, collectors, `Duration` | `mvn test -Dtest='Day5*'` |
| 6-7 | LeetCode in Java | 8 to 10 easy problems | |

Commit after each day.

## Coming from C++ and Python

- `==` on objects compares references, like comparing pointers. Use `.equals()` for strings
  and records. Enums are the exception: `==` is correct for them.
- `final` on a field stops you reassigning it. The list it points to can still change.
- `List.copyOf(x)` makes a read-only copy. `Collections.unmodifiableList(x)` is a read-only
  view, so it still shows later changes.
- `Optional<T>` says "there may be no value" in the type, where Python would return `None`.
- A record is close to a Python `@dataclass(frozen=True)`: you get the constructor,
  accessors, `equals`, `hashCode` and `toString`.
- A stream is like a chain of Python generator expressions. Nothing runs until the last
  step, such as `.toList()` or `.collect(...)`.

## Questions to answer out loud before Week 2

1. Why is `Applicant` a record but `PermitApplication` a class?
2. Why does `history()` not return the field directly?
3. What does the code gain from depending on `ApplicationRepository`, not the in-memory class?
4. `HashMap`, `LinkedHashMap`, `TreeMap`: when would you pick each?
