create table ad_selection (
      ad_selection_id UUID primary key
);

create table ad_impression (
       impression_id UUID primary key,
       ad_selection_id UUID not null unique references ad_selection(ad_selection_id),
       received_at timestamptz not null
);