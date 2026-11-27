package com.seochang.church.config;

import com.seochang.church.service.ChurchProfileService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** 최초 실행 시 성당 소개 페이지 기본 내용을 DB에 넣는다. 이미 저장된 내용이 있으면 아무것도 하지 않는다. */
@Component
public class ChurchProfileInitializer implements ApplicationRunner {

    private final ChurchProfileService churchProfileService;

    public ChurchProfileInitializer(ChurchProfileService churchProfileService) {
        this.churchProfileService = churchProfileService;
    }

    @Override
    public void run(ApplicationArguments args) {
        churchProfileService.seedDefaultsIfEmpty();
    }
}
