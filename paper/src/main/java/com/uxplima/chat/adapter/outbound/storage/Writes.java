package com.uxplima.chat.adapter.outbound.storage;

import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.TxSql;
import org.slf4j.Logger;

public final class Writes {

    private final Database database;
    private final Scheduler scheduler;
    private final Logger logger;

    Writes(Database database, Scheduler scheduler, Logger logger) {
        this.database = Objects.requireNonNull(database, "database");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    void later(String what, Consumer<TxSql> work) {
        scheduler.async(() -> now(what, work));
    }

    void now(String what, Consumer<TxSql> work) {
        try {
            database.inTransaction(work);
        } catch (RuntimeException failed) {
            logger.warn("Cannot write {}", what, failed);
        }
    }

    Database database() {
        return database;
    }

    Logger logger() {
        return logger;
    }
}
