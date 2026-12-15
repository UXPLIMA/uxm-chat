package com.uxplima.chat.adapter.outbound.paper;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.TagPurchases;
import com.uxplima.chat.domain.tag.TagPrice;
import com.uxplima.uxmlib.condition.ConditionLines;
import com.uxplima.uxmlib.condition.ConditionList;
import com.uxplima.uxmlib.condition.ConditionRequest;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.condition.currency.MoneyText;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.text.message.CatalogLine;
import com.uxplima.uxmlib.text.message.Messages;
import org.slf4j.Logger;

public final class PaperTagPurchases implements TagPurchases {

    private final Server server;
    private final Currencies currencies;
    private final MoneyText money;
    private final Messages messages;
    private final Effects effects;
    private final Logger logger;

    public PaperTagPurchases(
            Server server, Currencies currencies, MoneyText money, Messages messages, Effects effects, Logger logger) {
        this.server = Objects.requireNonNull(server, "server");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.money = Objects.requireNonNull(money, "money");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.effects = Objects.requireNonNull(effects, "effects");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public Outcome buy(Chatter buyer, TagPrice price) {
        Player player = server.getPlayer(buyer.id());
        if (player == null) {
            return Outcome.CONDITIONS;
        }
        if (!price.conditions().isEmpty() && !meets(buyer, player, price.conditions())) {
            effects.run(buyer.id(), buyer.name(), price.onFailure(), Map.of());
            return Outcome.CONDITIONS;
        }
        Optional<Currency> currency = currencyOf(price).filter(Currency::isReady);
        if (currency.isEmpty()) {
            return Outcome.NO_CURRENCY;
        }
        Money amount;
        try {
            amount = Money.of(currency.get().id(), price.amount());
        } catch (IllegalArgumentException unreadable) {
            logger.warn("A tag price of {} {} cannot be read", price.amount(), price.currency());
            return Outcome.NO_CURRENCY;
        }
        if (!currency.get().take(buyer.id(), amount)) {
            effects.run(buyer.id(), buyer.name(), price.onFailure(), Map.of());
            return Outcome.TOO_POOR;
        }
        effects.run(
                buyer.id(),
                buyer.name(),
                price.onSuccess(),
                Map.of("price", messages.expandLine(player, describe(price))));
        return Outcome.PAID;
    }

    @Override
    public String describe(TagPrice price) {
        try {
            return money.of(
                    Money.of(new CurrencyId(price.currency()), price.amount()),
                    shape -> CatalogLine.parse(shape).isPresent() ? shape + " amount=\"{amount}\"" : shape);
        } catch (IllegalArgumentException unreadable) {
            return price.amount() + " " + price.currency();
        }
    }

    private boolean meets(Chatter buyer, Player player, List<String> lines) {
        ConditionList.Builder builder = ConditionList.builder();
        try {
            lines.forEach(line -> builder.requireSilent(ConditionLines.read(line)));
        } catch (IllegalArgumentException broken) {
            logger.warn("A tag condition cannot be read, so the tag cannot be bought: {}", broken.getMessage());
            return false;
        }
        ConditionList conditions = builder.build();
        ConditionRequest request =
                ConditionRequest.builder(Operands.standard()).player(player).build();
        Boolean passed = buyer.onOwnThread(() -> conditions.test(request));
        return passed != null && passed;
    }

    private Optional<Currency> currencyOf(TagPrice price) {
        try {
            return currencies.byId(new CurrencyId(price.currency()));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }
}
