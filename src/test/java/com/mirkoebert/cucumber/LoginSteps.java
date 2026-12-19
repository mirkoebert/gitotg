package com.mirkoebert.cucumber;

import com.mirkoebert.config.LocaleOAuth2SuccessHandler;
import com.mirkoebert.handicap.HcpRepository;
import com.mirkoebert.handicap.HcpScoreEntity;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

public class LoginSteps {
        private static final String USER_ID = "gherkin-login-user";
        @Autowired
        private LocaleOAuth2SuccessHandler loginSuccessHandler;
        @Autowired
        private HcpRepository hcpRepository;
        private MockHttpServletResponse response;

        @Given("the login user has a handicap entry")
        public void theLoginUserHasAHandicapEntry() {
                hcpRepository.findByUserId(USER_ID).forEach(hcpRepository::delete);
                hcpRepository.save(HcpScoreEntity
                        .builder()
                        .userId(USER_ID)
                        .date(LocalDate.of(2026, 1, 15))
                        .hcp(32.1)
                        .build()
                );
        }

        @When("the user successfully logs in")
        public void theUserSuccessfullyLogsIn() throws Exception {
                OAuth2User oauth2User = new DefaultOAuth2User(
                                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                                Map.of("sub", USER_ID, "name", "Gherkin Golfer"),
                                "sub"
                );
                OAuth2AuthenticationToken authentication =
                                new OAuth2AuthenticationToken(oauth2User, oauth2User.getAuthorities(), "google");

                MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login/oauth2/code/google");
                response = new MockHttpServletResponse();

                loginSuccessHandler.onAuthenticationSuccess(request, response, authentication);
        }

        @Then("the cockpit page is loaded")
        public void theCockpitPageIsLoaded() {
                assertThat(response.getRedirectedUrl()).isEqualTo("/cockpit");
        }
}
