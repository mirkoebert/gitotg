package com.mirkoebert;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AboutPagePlaywrightIT {
        @LocalServerPort
        private int port;
        private Playwright playwright;
        private Browser browser;
        private Page page;

        @BeforeEach
        void startBrowser() {
                playwright = Playwright.create();
                browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
                page = browser.newPage();
        }

        @AfterEach
        void stopBrowser() {
                if (browser != null) {
                        browser.close();
                }
                if (playwright != null) {
                        playwright.close();
                }
        }

        @Test
        void aboutPage_showsHeadingAuthorAndGitHubLink() {
                page.navigate("http://localhost:" + port + "/about");

                assertThat(page).hasTitle("Gitotg: About");
                assertThat(page.locator("h1")).hasText("About Gitotg");
                assertThat(page.locator("a[href='https://github.com/mirkoebert/gitotg']")).isVisible();
                assertThat(page.getByText("Author: Mirko Ebert")).isVisible();
                assertThat(page.locator(
                                "a.dropdown-toggle",
                                new Page.LocatorOptions().setHasText("Results")
                )).isVisible();
                assertShortGameIndexIsUnderTraining();
                assertHandicapIsUnderResults("Results");
                assertDeeperExportMenu("Goal");
                page.setViewportSize(390, 844);
                page.navigate("http://localhost:" + port + "/about");
                page.locator("button.navbar-toggler").click();
                assertShortGameIndexIsUnderTraining();
                assertDeeperExportMenu("Goal");
                assertLoginDataNotice(
                                "Login data",
                                "Google or GitHub sends an account id.",
                                "They are not saved in the app database."
                );
        }

        @Test
        void loginPage_explainsWhatTheLoginStores() {
                page.navigate("http://localhost:" + port + "/login");

                assertThat(page).hasTitle("Login");
                assertLoginDataNotice(
                                "Login data",
                                "Google or GitHub sends an account id.",
                                "They are not saved in the app database."
                );
        }

        @Test
        void loginDataNotice_isShownInGerman() {
                page.navigate("http://localhost:" + port + "/login?lang=de");
                assertThat(page).hasTitle("Anmelden");
                assertLoginDataNotice(
                                "Login-Daten",
                                "Google oder GitHub übermittelt eine Konto-ID.",
                                "Sie werden nicht in der App-Datenbank gespeichert."
                );

                page.navigate("http://localhost:" + port + "/about?lang=de");
                assertThat(page).hasTitle("Gitotg: Über");
                assertThat(page.locator(
                                "a.dropdown-toggle",
                                new Page.LocatorOptions().setHasText("Ergebnisse")
                )).isVisible();
                assertShortGameIndexIsUnderTraining();
                assertHandicapIsUnderResults("Ergebnisse");
                assertDeeperExportMenu("Ziel");
                assertLoginDataNotice(
                                "Login-Daten",
                                "Google oder GitHub übermittelt eine Konto-ID.",
                                "Sie werden nicht in der App-Datenbank gespeichert."
                );
        }

        private void assertShortGameIndexIsUnderTraining() {
                page.locator(
                                "a.nav-link.dropdown-toggle",
                                new Page.LocatorOptions().setHasText("Training")
                ).click();
                assertThat(page.locator("ul.dropdown-menu a[href='/short-game-index']")).isVisible();
                assertThat(page.locator("a.nav-link[href='/short-game-index']")).hasCount(0);
        }

        private void assertHandicapIsUnderResults(final String menuLabel) {
                page.locator("a.dropdown-toggle", new Page.LocatorOptions().setHasText(menuLabel)).click();
                assertThat(page.locator("ul.dropdown-menu a[href='/handicap/input']")).isVisible();
                assertThat(page.locator("a.nav-link[href='/handicap/input']")).hasCount(0);
        }

        private void assertDeeperExportMenu(final String goalLabel) {
                page.locator("a.dropdown-toggle", new Page.LocatorOptions().setHasText("Deeper")).click();
                assertThat(page.locator("ul.dropdown-menu a[href='/timeline']")).isVisible();
                assertThat(page.locator("a.nav-link[href='/timeline']")).hasCount(0);
                assertThat(page.locator("ul.dropdown-menu a[href='/analytics']")).isVisible();
                assertThat(page.locator("a.nav-link[href='/analytics']")).hasCount(0);
                assertThat(page.locator("ul.dropdown-menu a[href='/api/export/all']")).hasText("Export");
                assertThat(page.locator(
                                "ul.navbar-nav > li > a.nav-link",
                                new Page.LocatorOptions().setHasText(goalLabel)
                )).hasCount(0);
                page.locator(
                                "ul.dropdown-menu a.dropdown-item.dropdown-toggle",
                                new Page.LocatorOptions().setHasText(goalLabel)
                ).click();
                assertThat(page.locator("ul.dropdown-menu a[href='/goal/break100']")).isVisible();
                assertThat(page.locator("ul.dropdown-menu a[href='/goal/break90']")).isVisible();
                assertThat(page.locator("ul.dropdown-menu a[href='/goal/break80']")).isVisible();
                assertThat(page.locator("ul.dropdown-menu a[href='/goal/alltime']")).isVisible();
        }

        private void assertLoginDataNotice(final String heading, final String storedId, final String notInDatabase) {
                assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(heading))).isVisible();
                assertThat(page.getByText(storedId)).isVisible();
                assertThat(page.getByText(notInDatabase)).isVisible();
        }
}
