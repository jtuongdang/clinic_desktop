package vn.clinicmanagement.web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import vn.clinicmanagement.web.paraclinical.HisParaclinicalController;
import vn.clinicmanagement.web.examination.HisExaminationController;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class HisContextTest {
    @Test
    void createsExaminationAndImagingControllersWithoutConnectingToTheAiService() {
        try (var context = new SpringApplicationBuilder(ClinicSpringBootApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.main.lazy-initialization=false",
                        "--clinic.jwt.secret=unit-test-only-key-not-for-a-running-installation")) {
            assertNotNull(context.getBean(HisExaminationController.class));
            assertNotNull(context.getBean(HisParaclinicalController.class));
        }
    }
}
