package com.hiba.tamouili.scheduler;

import com.hiba.tamouili.service.FinancementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RetardScheduler {

    private final FinancementService financementService;

    @Scheduled(cron = "0 0 1 * * *")
    public void verifierRetards() {
        log.info("RetardScheduler: vérification des retards...");
        financementService.verifierEtMarquerRetards();
        log.info("RetardScheduler: terminé.");
    }
}
