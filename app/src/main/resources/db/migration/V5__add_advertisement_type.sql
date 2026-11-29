alter table advertisement add advertisement_type varchar(10) not null default 'PURCHASE'
    check(advertisement_type in ('PURCHASE', 'SIGN_UP', 'LEAD'));

alter table advertisement alter column advertisement_type drop default;