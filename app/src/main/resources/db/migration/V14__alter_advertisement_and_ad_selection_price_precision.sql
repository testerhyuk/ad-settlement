-- advertisement
ALTER TABLE advertisement
DROP CONSTRAINT ck_advertisement_budget_non_negative,
    ALTER COLUMN budget_amount TYPE NUMERIC(19, 3),
    ALTER COLUMN impression_price TYPE NUMERIC(19, 0),
    ALTER COLUMN conversion_price TYPE NUMERIC(19, 0);

-- ad_selection
ALTER TABLE ad_selection
ALTER COLUMN impression_price TYPE NUMERIC(19, 0),
    ALTER COLUMN conversion_price TYPE NUMERIC(19, 0),
    ALTER COLUMN expected_ecpm TYPE NUMERIC(19, 8);