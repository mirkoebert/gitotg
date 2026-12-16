package com.mirkoebert.welcome;

import com.mirkoebert.user.CurrentUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
@Slf4j
public class FirstTimePrimaryController {
        private final SampleDataService sampleDataService;
        private final CurrentUserService currentUserService;

        @GetMapping("/first-time")
        public String getFirstTime() {
                log.info("first-time page");
                return "welcome/first-time";
        }

        @PostMapping("/first-time")
        public String createExampleData() {
                val user = currentUserService.getCurrentUser();
                log.info("Creating example data for user {}", user.id());
                sampleDataService.createExampleData(user.id());
                log.info("Example data request finished for user {}", user.id());
                return "redirect:/cockpit";
        }
}
