package com.mirkoebert.cucumber;

import com.mirkoebert.playedrounds.PlayedRoundRepository;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import java.util.List;
import java.util.Map;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class EclecticSteps {
        static final String USER_ID = "gherkin-eclectic-user";
        @Autowired
        private WebApplicationContext webApplicationContext;
        @Autowired
        private PlayedRoundRepository playedRoundRepository;
        private MockMvc mockMvc;
        static String cockpitHtml;

        @After
        public void clearAuthentication() {
                SecurityContextHolder.clearContext();
        }

        @Given("I am an authenticated user")
        public void iAmAnAuthenticatedUser() {
                playedRoundRepository.findByUserId(USER_ID).forEach(playedRoundRepository::delete);
                OAuth2User oauth2User = new DefaultOAuth2User(
                                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                                Map.of("sub", USER_ID, "name", "Eclectic Golfer"),
                                "sub"
                );
                SecurityContextHolder
                        .getContext()
                        .setAuthentication(
                                        new OAuth2AuthenticationToken(oauth2User, oauth2User.getAuthorities(), "google")
                        );
                mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        }

        @When("I open the cockpit page")
        public void iOpenTheCockpitPage() throws Exception {
                cockpitHtml = mockMvc
                        .perform(get("/cockpit").param("lang", "en"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        }
}
