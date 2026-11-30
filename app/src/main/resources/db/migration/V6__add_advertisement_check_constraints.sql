ALTER TABLE advertisement
    ADD CONSTRAINT ck_advertisement_budget_non_negative
        CHECK (budget_amount >= 0),

    ADD CONSTRAINT ck_advertisement_impression_price_positive
        CHECK (impression_price > 0),

    ADD CONSTRAINT ck_advertisement_conversion_price_positive
        CHECK (conversion_price > 0),

    ADD CONSTRAINT ck_advertisement_valid_period
        CHECK (started_at < expired_at);