package com.cssim.web;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Decides what "/" shows: the landing page for visitors, the app for anyone already signed in.
 * The Unity simulation links to "/" both to sign in and to get back to the labs, so both cases
 * have to land somewhere sensible.
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String home(Authentication authentication) {
        return isSignedIn(authentication) ? "forward:/index.html" : "forward:/landing.html";
    }

    private static boolean isSignedIn(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
