# Permit & License Application Tracker API

A back end for a permit office. Applicants submit permit or license applications, staff
review and approve or deny them, and every status change is logged.

**Status:**  the core domain in plain Java 21. There is no API or database yet.

## Run the tests

You need JDK 21 and Maven. IntelliJ IDEA includes Maven and can download the JDK for you.

```
mvn test
mvn test -Dtest='Day1*'
```

## Status rules

| From | Can move to |
| --- | --- |
| DRAFT | SUBMITTED, WITHDRAWN |
| SUBMITTED | IN_REVIEW, WITHDRAWN |
| IN_REVIEW | NEEDS_INFO, APPROVED, DENIED, WITHDRAWN |
| NEEDS_INFO | IN_REVIEW, WITHDRAWN |
| APPROVED, DENIED, WITHDRAWN | nothing, these are final |


