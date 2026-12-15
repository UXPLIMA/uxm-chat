package com.uxplima.chat.adapter.outbound.storage;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import org.slf4j.Logger;

public final class Stores {

    private final SqlNames names;
    private final SqlProfiles profiles;
    private final SqlIgnores ignores;
    private final SqlChannels channels;
    private final SqlChatLog chatLog;
    private final SqlMutes mutes;
    private final SqlFriends friends;
    private final SqlMail mail;
    private final SqlQuickReplies quickReplies;
    private final SqlNicks nicks;
    private final SqlTags tags;
    private final SqlTagProfiles tagProfiles;
    private final SqlColours colours;
    private final SqlAudit audit;
    private final SqlBundles bundles;
    private final SqlGameScores gameScores;
    private final SqlSnapshots snapshots;
    private final Writes writes;

    public Stores(Database database, StorageSettings storage, Scheduler scheduler, Logger logger, Clock clock) {
        Objects.requireNonNull(storage, "storage");
        this.writes = new Writes(database, scheduler, logger);
        this.names = new SqlNames(writes, storage.table("players"));
        this.profiles = new SqlProfiles(writes, storage.table("profile"));
        this.ignores = new SqlIgnores(writes, storage.table("ignores"));
        this.channels = new SqlChannels(writes, storage.table("channels"));
        this.chatLog = new SqlChatLog(writes, storage.table("chat_log"));
        this.mutes = new SqlMutes(writes, storage.table("mutes"), clock);
        this.friends = new SqlFriends(writes, storage.table("friends"), storage.table("friend_requests"), clock);
        this.mail = new SqlMail(writes, storage.table("mail"));
        this.quickReplies = new SqlQuickReplies(writes, storage.table("quick_replies"));
        this.nicks = new SqlNicks(writes, storage.table("nicks"));
        this.tags = new SqlTags(writes, storage.table("tags"));
        this.tagProfiles = new SqlTagProfiles(
                writes, storage.table("tag_worn"), storage.table("tag_owned"), storage.table("tag_favourites"));
        this.colours = new SqlColours(writes, storage.table("colour"));
        this.audit = new SqlAudit(writes, storage.table("audit"));
        this.bundles = new SqlBundles(writes, storage.table("bundles"));
        this.gameScores = new SqlGameScores(writes, storage.table("game_scores"));
        this.snapshots = new SqlSnapshots(writes, storage.table("snapshots"));
    }

    public SqlNames names() {
        return names;
    }

    public SqlProfiles profiles() {
        return profiles;
    }

    public SqlIgnores ignores() {
        return ignores;
    }

    public SqlChannels channels() {
        return channels;
    }

    public SqlChatLog chatLog() {
        return chatLog;
    }

    public SqlMutes mutes() {
        return mutes;
    }

    public SqlFriends friends() {
        return friends;
    }

    public SqlMail mail() {
        return mail;
    }

    public SqlQuickReplies quickReplies() {
        return quickReplies;
    }

    public SqlNicks nicks() {
        return nicks;
    }

    public SqlTags tags() {
        return tags;
    }

    public SqlTagProfiles tagProfiles() {
        return tagProfiles;
    }

    public SqlColours colours() {
        return colours;
    }

    public SqlAudit audit() {
        return audit;
    }

    public SqlBundles bundles() {
        return bundles;
    }

    public SqlGameScores gameScores() {
        return gameScores;
    }

    public SqlSnapshots snapshots() {
        return snapshots;
    }

    public Writes writes() {
        return writes;
    }

    public void load(UUID player, List<PlayerCache> more) {
        for (PlayerCache cache : caches(more)) {
            try {
                cache.load(player);
            } catch (RuntimeException unreadable) {
                writes.logger()
                        .warn(
                                "Cannot read {} for {}; they start with defaults",
                                cache.getClass().getSimpleName(),
                                player,
                                unreadable);
            }
        }
    }

    public void unload(UUID player, List<PlayerCache> more) {
        caches(more).forEach(cache -> cache.unload(player));
    }

    private List<PlayerCache> caches(List<PlayerCache> more) {
        List<PlayerCache> all =
                new ArrayList<>(List.of(profiles, ignores, mutes, friends, quickReplies, nicks, tagProfiles, colours));
        all.addAll(more);
        return all;
    }
}
