package com.mirkoebert.welcome;

import com.mirkoebert.handicap.HcpRepository;
import com.mirkoebert.playedrounds.PlayedRoundRepository;
import com.mirkoebert.user.CurrentUser;
import com.mirkoebert.user.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import java.util.regex.Pattern;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * GET /first-time for a user with no handicap rows and no played rounds.
 * Example-data, replace, and delete wording is not asserted.
 */
@SpringBootTest
class FirstTimePageIT {
        private static final String USER_ID = "first-time-user";
        private static final String LOGIN_DATA_TITLE_EN = "Login data";
        private static final String LOGIN_DATA_P1_EN =
                        "Google or GitHub sends an account id. That id is stored with the "
                        + "scores, rounds, goals, and language you save in this app.";
        private static final String LOGIN_DATA_P2_EN =
                        "Name, email, and profile picture stay in the login session. They "
                        + "are not saved in the app database.";
        private static final String LOGIN_DATA_TITLE_DE = "Login-Daten";
        private static final String LOGIN_DATA_P1_DE =
                        "Google oder GitHub übermittelt eine Konto-ID. Diese ID wird mit "
                        + "den Ergebnissen, Runden, Zielen und der Sprache gespeichert, die "
                        + "du in dieser App sicherst.";
        private static final String LOGIN_DATA_P2_DE =
                        "Name, E-Mail und Profilbild bleiben in der Login-Sitzung. Sie "
                        + "werden nicht in der App-Datenbank gespeichert.";
        private static final Pattern LOGOUT_FORM =
                        Pattern.compile("(?is)<form\\b[^>]*\\baction\\s*=\\s*['\"][^'\"]*/logout['\"][^>]*>.*?</form>");
        private static final Pattern SUBMIT_BUTTON =
                        Pattern.compile("(?is)<button\\b(?![^>]*\\btype\\s*=\\s*['\"]button['\"])[^>]*>");
        private static final Pattern SUBMIT_INPUT =
                        Pattern.compile("(?is)<input\\b[^>]*\\btype\\s*=\\s*['\"]submit['\"][^>]*>");
        @Autowired
        private WebApplicationContext webApplicationContext;
        @Autowired
        private HcpRepository hcpRepository;
        @Autowired
        private PlayedRoundRepository playedRoundRepository;
        @MockitoBean
        private CurrentUserService currentUserService;
        private MockMvc mockMvc;

        @BeforeEach
        void loggedIn() {
                // no security filters - the page reads the user through CurrentUserService, which is mocked
                mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
                when(currentUserService.getCurrentUser())
                        .thenReturn(new CurrentUser(USER_ID, "First Time", "first-time@example.com", null));
        }

        @Test
        void getFirstTime_whenUserHasNoHandicapRowsAndNoPlayedRounds_isOk() throws Exception {
                assertThat(hcpRepository.countByUserId(USER_ID)).isZero();
                assertThat(playedRoundRepository.findByUserId(USER_ID)).isEmpty();

                welcomePage("en");
        }

        @Test
        void getFirstTime_showsTheSameLoginDataNoticeAsTheAboutPage() throws Exception {
                final String english = welcomePage("en");
                assertThat(english).contains(LOGIN_DATA_TITLE_EN, LOGIN_DATA_P1_EN, LOGIN_DATA_P2_EN);

                final String german = welcomePage("de");
                assertThat(german).contains(LOGIN_DATA_TITLE_DE, LOGIN_DATA_P1_DE, LOGIN_DATA_P2_DE);
        }

        @Test
        void getFirstTime_hasAControlThatSubmitsExampleData() throws Exception {
                assertThat(hasExampleDataSubmitControl(welcomePage("en"))).isTrue();
        }

        private String welcomePage(final String lang) throws Exception {
                return mockMvc
                        .perform(get("/first-time").param("lang", lang))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        }

        /**
         * A button (default or type=submit) or a submit input.
         * The navbar toggler is type=button, and the logout form is not this control.
         */
        private static boolean hasExampleDataSubmitControl(final String html) {
                final String withoutLogout = LOGOUT_FORM.matcher(html).replaceAll("");
                return SUBMIT_BUTTON.matcher(withoutLogout).find() || SUBMIT_INPUT.matcher(withoutLogout).find();
        }
}
