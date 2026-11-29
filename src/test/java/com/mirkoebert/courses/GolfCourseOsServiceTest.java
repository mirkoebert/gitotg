package com.mirkoebert.courses;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@Import(GolfCourseOsService.class)
class GolfCourseOsServiceTest {
        @Autowired
        private GolfCourseOsService cut;

        @Test
        void findAll_returnsGolfplatzTessin_withId22068593() {
                List<GolfCourseOs> courses = cut.findAll();

                assertThat(courses).isNotNull().isNotEmpty();
                assertThat(courses)
                                .filteredOn(course -> "Golfplatz Tessin".equals(course.name()))
                                .singleElement()
                                .extracting(GolfCourseOs::id)
                                .isEqualTo(22068593L);
        }
}
