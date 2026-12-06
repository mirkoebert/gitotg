package com.mirkoebert.courses;

import com.mirkoebert.playedrounds.GolfCourse;
import com.mirkoebert.playedrounds.GolfCourseRepository;
import com.mirkoebert.playedrounds.Hole;
import com.mirkoebert.user.CurrentUser;
import com.mirkoebert.user.CurrentUserService;
import lombok.SneakyThrows;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
class ImportCoursePrimaryControllerIT {
        private static final String TEST_USER = "import-course-user";
        private static final String TESSIN_NAME = "Golfplatz Tessin";
        private static final long TESSIN_ID = 22068593L;
        private static final long UNKNOWN_ID = 1L;
        private static final GolfCourseOs TESSIN = new GolfCourseOs(TESSIN_NAME, TESSIN_ID);
        private static final String IMPORT_VIEW = "courses/import";
        private static final String IMPORT_PATH = "/golfcourse/import";
        private static final String ERROR_KEY = "importcourse.error";
        private static final String ENGLISH_ERROR = "The course could not be imported";
        @Autowired
        private WebApplicationContext webApplicationContext;
        @Autowired
        private GolfCourseRepository golfCourseRepository;
        @MockitoBean
        private CurrentUserService currentUserService;
        @MockitoBean
        private GolfCourseDetailsService golfCourseDetailsService;
        private MockMvc mockMvc;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
                when(currentUserService.getCurrentUser())
                        .thenReturn(new CurrentUser(TEST_USER, "T. Ester", "t.ester@ebert-p.com", null));
                deleteInsertedCourses();
        }

        @AfterEach
        void deleteInsertedCourses() {
                golfCourseRepository.deleteById(TESSIN_ID);
                golfCourseRepository.deleteById(UNKNOWN_ID);
        }

        @SneakyThrows
        @Test
        void getImport_english_rendersCatalogAndNavbar() {
                final String html = page("en");

                assertThat(html).contains("<title>Gitotg: Import course</title>");
                assertThat(html).contains(">Import course</h1>");
                assertThat(html).contains(">Import</button>");
                assertThat(html).contains(TESSIN_NAME);
                assertThat(html).containsPattern(
                                "name=\"osmId\"[^>]*value=\"22068593\"|value=\"22068593\"[^>]*name=\"osmId\""
                );
                assertThat(html).contains("method=\"post\"");
                assertThat(html).contains("action=\"" + IMPORT_PATH + "\"");
                assertThat(html).contains("dropdown-toggle");
                assertThat(html).contains("dropdown-menu");
                assertThat(html).contains("dropdown-item");
                assertThat(html).contains("Played Rounds");
                assertThat(html).contains("Add Round");
                assertThat(html).contains("Import course");
                assertThat(html).contains("href=\"" + IMPORT_PATH + "\"");
                assertThat(html).containsPattern("href=\"/golfcourse\"(?!/)");
        }

        @SneakyThrows
        @Test
        void getImport_german_rendersCopy() {
                final String html = page("de");

                assertThat(html).contains("<title>Gitotg: Platz importieren</title>");
                assertThat(html).contains(">Platz importieren</h1>");
                assertThat(html).contains(">Importieren</button>");
                assertThat(html).contains("Gespielte Runden");
                assertThat(html).contains("Runde hinzufügen");
                assertThat(html).contains("Platz importieren");
        }

        @SneakyThrows
        @Test
        void getImport_listsCoursesInAlphabeticOrder() {
                final String html = page("en");
                final List<String> names = html
                        .lines()
                        .map(String::trim)
                        .filter(line -> line.startsWith("<span>") && line.endsWith("</span>"))
                        .map(line -> line.substring("<span>".length(), line.length() - "</span>".length()))
                        .toList();

                assertThat(names).isNotEmpty().isSortedAccordingTo(germanNameOrder());
        }

        @SneakyThrows
        @Test
        void getImport_courseAlreadyStored_hidesCourse() {
                golfCourseRepository.save(GolfCourse
                        .builder()
                        .osmId(TESSIN_ID)
                        .name(TESSIN_NAME)
                        .holes(List.of())
                        .build()
                );

                final String html = page("en");

                assertThat(html).contains("<title>Gitotg: Import course</title>");
                assertThat(html).doesNotContain(TESSIN_NAME);
                assertThat(html).doesNotContain(Long.toString(TESSIN_ID));
        }

        @SneakyThrows
        @Test
        void postImport_detailsPresent_redirectsAndStoresHole() {
                when(golfCourseDetailsService.findDetails(TESSIN))
                        .thenReturn(GolfCourse
                                .builder()
                                .name(TESSIN_NAME)
                                .holes(List.of(Hole.builder().number(1).par(4).build()))
                                .build()
                        );

                mockMvc
                        .perform(post(IMPORT_PATH).param("lang", "en").param("osmId", Long.toString(TESSIN_ID)))
                        .andExpect(status().isFound())
                        .andExpect(redirectedUrl(IMPORT_PATH));

                verify(currentUserService, atLeastOnce()).getCurrentUser();
                verify(golfCourseDetailsService).findDetails(TESSIN);
                assertThat(golfCourseRepository.findById(TESSIN_ID))
                        .isPresent()
                        .get()
                        .satisfies(course -> {
                                assertThat(course.getOsmId()).isEqualTo(TESSIN_ID);
                                assertThat(course.getHoles())
                                        .singleElement()
                                        .satisfies(hole -> {
                                                assertThat(hole.getNumber()).isEqualTo(1);
                                                assertThat(hole.getPar()).isEqualTo(4);
                                        });
                        });
        }

        @SneakyThrows
        @Test
        void postImport_detailsNull_showsEnglishError() {
                when(golfCourseDetailsService.findDetails(TESSIN)).thenReturn(null);

                final String html = postImportExpectingError(TESSIN_ID);

                assertThat(html).contains(ENGLISH_ERROR);
                assertThat(html).contains(TESSIN_NAME);
                verify(golfCourseDetailsService).findDetails(TESSIN);
                assertThat(golfCourseRepository.findById(TESSIN_ID)).isEmpty();
        }

        @SneakyThrows
        @Test
        void postImport_unknownId_showsEnglishErrorWithoutDetails() {
                final String html = postImportExpectingError(UNKNOWN_ID);

                assertThat(html).contains(ENGLISH_ERROR);
                assertThat(html).contains(TESSIN_NAME);
                verifyNoInteractions(golfCourseDetailsService);
                assertThat(golfCourseRepository.findById(UNKNOWN_ID)).isEmpty();
                assertThat(golfCourseRepository.findById(TESSIN_ID)).isEmpty();
        }

        @SneakyThrows
        private String page(final String lang) {
                final String html = mockMvc
                        .perform(get(IMPORT_PATH).param("lang", lang))
                        .andExpect(status().isOk())
                        .andExpect(view().name(IMPORT_VIEW))
                        .andExpect(model().attributeExists("courses"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
                verify(currentUserService, atLeastOnce()).getCurrentUser();
                return html;
        }

        private static Comparator<String> germanNameOrder() {
                final Collator collator = Collator.getInstance(Locale.GERMAN);
                collator.setStrength(Collator.SECONDARY);
                return (left, right) -> collator.compare(left, right);
        }

        @SneakyThrows
        private String postImportExpectingError(final long osmId) {
                final String html = mockMvc
                        .perform(post(IMPORT_PATH).param("lang", "en").param("osmId", Long.toString(osmId)))
                        .andExpect(status().isOk())
                        .andExpect(view().name(IMPORT_VIEW))
                        .andExpect(model().attribute("error", ERROR_KEY))
                        .andExpect(model().attributeExists("courses"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
                verify(currentUserService, atLeastOnce()).getCurrentUser();
                return html;
        }
}
