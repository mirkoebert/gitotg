package com.mirkoebert.courses;

import com.mirkoebert.user.CurrentUser;
import com.mirkoebert.user.CurrentUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ImportCoursePrimaryController {
        private final GolfCourseImportService golfCourseImportService;
        private final CurrentUserService currentUserService;

        @GetMapping("/golfcourse/import")
        public @NonNull String getPage(@NonNull final Model model) {
                log.info("Get import course page");
                logCurrentUser();
                model.addAttribute("courses", golfCourseImportService.findImportable());
                log.info("Rendered import course page");
                return "courses/import";
        }

        @PostMapping("/golfcourse/import")
        public @NonNull String importCourse(@RequestParam final long osmId, @NonNull final Model model) {
                log.info("Import course {}", osmId);
                logCurrentUser();
                if (!golfCourseImportService.importCourse(osmId)) {
                        log.error("Golf course {} could not be imported", osmId);
                        model.addAttribute("error", "importcourse.error");
                        model.addAttribute("courses", golfCourseImportService.findImportable());
                        return "courses/import";
                }
                log.info("Imported golf course {}", osmId);
                return "redirect:/golfcourse/import";
        }

        private void logCurrentUser() {
                final CurrentUser user = currentUserService.getCurrentUser();
                if (user == null) {
                        log.error("Current user is missing");
                        return;
                }
                if (user.id() == null) {
                        log.error("Current user id is missing");
                        return;
                }
                log.info("Current user {}", user.id());
        }
}
