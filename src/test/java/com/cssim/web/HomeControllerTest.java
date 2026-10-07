package com.cssim.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class HomeControllerTest {

    private final HomeController controller = new HomeController();

    @Test
    void visitorWithNoSessionSeesLandingPage() {
        assertThat(controller.home(null)).isEqualTo("forward:/landing.html");
    }

    @Test
    void anonymousTokenSeesLandingPage() {
        AnonymousAuthenticationToken anonymous = new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));

        assertThat(controller.home(anonymous)).isEqualTo("forward:/landing.html");
    }

    @Test
    void signedInUserGoesStraightToTheApp() {
        UsernamePasswordAuthenticationToken signedIn = UsernamePasswordAuthenticationToken.authenticated(
                "student", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        assertThat(controller.home(signedIn)).isEqualTo("forward:/index.html");
    }
}
