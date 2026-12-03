alter table advertisement add column landing_url text not null default 'http://www.test.com';

alter table advertisement alter column landing_url drop default;