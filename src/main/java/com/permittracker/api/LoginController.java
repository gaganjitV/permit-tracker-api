package com.permittracker.api;

import com.permittracker.service.CurrentUser;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the web page who is logged in, so it knows which screens to show. */
@RestController
public class LoginController {

    @GetMapping("/me")
    public CurrentUser me(Authentication login) {
        return ApplicationController.currentUser(login);
    }
}
