package com.mirkoebert.playedrounds;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.collection.spi.PersistentCollection;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "golf_course")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Slf4j
public class GolfCourse {
        @Id
        private long osmId;
        private String name;
        @ElementCollection(fetch = FetchType.EAGER)
        @CollectionTable(name = "golf_course_hole", joinColumns = @JoinColumn(name = "golf_course_osm_id"))
        @OrderColumn(name = "holes_order")
        private List<Hole> holes;

        @PrePersist
        @PreUpdate
        void copyHolesForPersistence() {
                if (holes instanceof PersistentCollection) {
                        return;
                }
                if (holes == null) {
                        log.error("Golf course holes are missing");
                        holes = new ArrayList<>();
                        return;
                }
                if (!(holes instanceof ArrayList<?>)) {
                        // Hibernate cannot flush an immutable List.of() element collection.
                        holes = new ArrayList<>(holes);
                }
        }

        public static class GolfCourseBuilder {
                public GolfCourse build() {
                        final List<Hole> mutableHoles;
                        if (holes == null) {
                                log.error("Golf course holes are missing");
                                mutableHoles = new ArrayList<>();
                        } else {
                                mutableHoles = new ArrayList<>(holes);
                        }
                        return new GolfCourse(osmId, name, mutableHoles);
                }
        }
}
