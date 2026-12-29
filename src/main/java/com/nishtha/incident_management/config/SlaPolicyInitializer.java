package com.nishtha.incident_management.config;

import com.nishtha.incident_management.entity.SlaPolicy;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.repository.SlaPolicyRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class SlaPolicyInitializer implements CommandLineRunner {

    private final SlaPolicyRepository slaPolicyRepository;

    public SlaPolicyInitializer(SlaPolicyRepository slaPolicyRepository) {
        this.slaPolicyRepository = slaPolicyRepository;
    }

    @Override
    public void run(String... args) {

        createPolicyIfMissing(IncidentPriority.CRITICAL, 15, 240);
        createPolicyIfMissing(IncidentPriority.HIGH, 30, 480);
        createPolicyIfMissing(IncidentPriority.MEDIUM, 120, 1440);
        createPolicyIfMissing(IncidentPriority.LOW, 240, 2880);
    }

    private void createPolicyIfMissing(
            IncidentPriority priority,
            int responseMinutes,
            int resolutionMinutes) {

        if (slaPolicyRepository.findByPriority(priority).isEmpty()) {

            SlaPolicy policy = new SlaPolicy();

            policy.setPriority(priority);
            policy.setResponseTimeMinutes(responseMinutes);
            policy.setResolutionTimeMinutes(resolutionMinutes);
            policy.setEnabled(true);

            slaPolicyRepository.save(policy);
        }
    }
}