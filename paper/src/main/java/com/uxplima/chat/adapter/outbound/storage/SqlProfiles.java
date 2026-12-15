package com.uxplima.chat.adapter.outbound.storage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.chat.application.port.InfractionStore;
import com.uxplima.chat.application.port.MembershipStore;
import com.uxplima.chat.application.port.RulesStore;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.domain.channel.ChannelId;
import com.uxplima.chat.domain.channel.Membership;
import com.uxplima.chat.domain.settings.MentionStyle;
import com.uxplima.chat.domain.settings.PlayerSettings;
import com.uxplima.chat.domain.settings.Toggle;
import org.jspecify.annotations.Nullable;

public final class SqlProfiles implements SettingsStore, MembershipStore, RulesStore, InfractionStore, PlayerCache {

    private static final List<String> COLUMNS = List.of(
            "player_id",
            "toggles_off",
            "mention_style",
            "dnd_reply",
            "active_channel",
            "listening",
            "rules_version",
            "points",
            "points_decayed");

    private record Profile(
            PlayerSettings settings, @Nullable Membership membership, int rules, Score score) {

        static Profile empty() {
            return new Profile(PlayerSettings.defaults(), null, 0, new Score(0, Instant.EPOCH));
        }
    }

    private final Writes writes;
    private final String table;
    private final Map<UUID, Profile> loaded = new ConcurrentHashMap<>();

    SqlProfiles(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void load(UUID player) {
        Optional<Profile> row = writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT * FROM " + table + " WHERE player_id = ?",
                        statement -> statement.setString(1, player.toString()),
                        SqlProfiles::row));
        loaded.put(player, row.orElseGet(Profile::empty));
    }

    @Override
    public void unload(UUID player) {
        loaded.remove(player);
    }

    @Override
    public PlayerSettings settingsOf(UUID player) {
        return profile(player).settings();
    }

    @Override
    public void saveSettings(UUID player, PlayerSettings settings) {
        update(player, profile -> new Profile(settings, profile.membership(), profile.rules(), profile.score()));
    }

    @Override
    public Optional<Membership> membershipOf(UUID player) {
        return Optional.ofNullable(profile(player).membership());
    }

    @Override
    public void saveMembership(UUID player, Membership membership) {
        update(player, profile -> new Profile(profile.settings(), membership, profile.rules(), profile.score()));
    }

    @Override
    public int accepted(UUID player) {
        return profile(player).rules();
    }

    @Override
    public void accept(UUID player, int version) {
        update(player, profile -> new Profile(profile.settings(), profile.membership(), version, profile.score()));
    }

    @Override
    public Score scoreOf(UUID player) {
        return profile(player).score();
    }

    @Override
    public void saveScore(UUID player, Score score) {
        update(player, profile -> new Profile(profile.settings(), profile.membership(), profile.rules(), score));
    }

    @Override
    public void clearScore(UUID player) {
        saveScore(player, new Score(0, Instant.EPOCH));
    }

    private Profile profile(UUID player) {
        Profile held = loaded.get(player);
        return held != null ? held : Profile.empty();
    }

    private void update(UUID player, java.util.function.UnaryOperator<Profile> change) {
        Profile next = change.apply(profile(player));
        if (loaded.containsKey(player)) {
            loaded.put(player, next);
        }
        String upsert = writes.database().dialect().upsert(table, "player_id", COLUMNS);
        writes.later(
                "the profile of " + player,
                sql -> sql.update(upsert, statement -> {
                    Membership membership = next.membership();
                    statement.setString(1, player.toString());
                    statement.setString(
                            2,
                            String.join(
                                    ",",
                                    next.settings().off().stream()
                                            .map(Enum::name)
                                            .sorted()
                                            .toList()));
                    statement.setString(3, next.settings().mentionStyle().name());
                    statement.setString(4, next.settings().dndReply());
                    statement.setString(
                            5, membership == null ? "" : membership.active().value());
                    statement.setString(
                            6,
                            membership == null
                                    ? ""
                                    : String.join(
                                            ",",
                                            membership.listening().stream()
                                                    .map(ChannelId::value)
                                                    .sorted()
                                                    .toList()));
                    statement.setInt(7, next.rules());
                    statement.setInt(8, next.score().points());
                    statement.setLong(9, next.score().decayedAt().toEpochMilli());
                }));
    }

    private static Profile row(ResultSet row) throws SQLException {
        Set<Toggle> off = EnumSet.noneOf(Toggle.class);
        for (String name : row.getString("toggles_off").split(",", -1)) {
            Arrays.stream(Toggle.values())
                    .filter(toggle -> toggle.name().equals(name))
                    .forEach(off::add);
        }
        String styleName = row.getString("mention_style");
        MentionStyle style = Arrays.stream(MentionStyle.values())
                .filter(value -> value.name().equals(styleName))
                .findFirst()
                .orElse(MentionStyle.SOUND);
        PlayerSettings settings = new PlayerSettings(off, style, row.getString("dnd_reply"));
        Membership membership = null;
        String active = row.getString("active_channel");
        if (!active.isEmpty()) {
            try {
                Set<ChannelId> listening = new LinkedHashSet<>();
                for (String id : row.getString("listening").split(",", -1)) {
                    if (!id.isEmpty()) {
                        listening.add(new ChannelId(id));
                    }
                }
                membership = new Membership(new ChannelId(active), listening);
            } catch (IllegalArgumentException renamed) {
                membership = null;
            }
        }
        return new Profile(
                settings,
                membership,
                row.getInt("rules_version"),
                new Score(row.getInt("points"), Instant.ofEpochMilli(row.getLong("points_decayed"))));
    }
}
