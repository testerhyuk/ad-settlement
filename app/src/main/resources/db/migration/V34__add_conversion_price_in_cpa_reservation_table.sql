alter table cpa_reservation
    add column conversion_price numeric(19, 3);

update cpa_reservation
    set conversion_price = reservation_amount;

alter table cpa_reservation
    alter column conversion_price set not null;