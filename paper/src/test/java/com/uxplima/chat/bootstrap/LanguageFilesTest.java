package com.uxplima.chat.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import com.uxplima.chat.adapter.inbound.command.AdminCommand;
import com.uxplima.uxmlib.command.annotation.LanguageCoverage;
import org.junit.jupiter.api.Test;

class LanguageFilesTest {

    @Test
    void everyLanguageFileHasEveryLineAndDescribesEveryCommand() {
        assertThat(LanguageCoverage.missing(AdminCommand.class, AllKeys.all())).isEmpty();
    }
}
