package com.permittracker;

import org.springframework.test.context.ActiveProfiles;

/** Runs every ApiWorkflow test with the in-memory storage. Needs nothing installed. */
@ActiveProfiles("memory")
class MemoryApiTest extends ApiWorkflow {
}
