CREATE TABLE word_learning_progress
(
    id                           blob         not null primary key,
    owner_id                     varchar(255) not null,
    word_id                      blob         not null,
    mode                         varchar(255) not null check (mode in ('CONTEXT', 'TRANSLATE')),
    level                        integer      not null,
    last_reviewed_at             timestamp    not null,
    inactivity_period_started_at timestamp    not null,
    version                      bigint       not null,
    constraint uq_word_learning_progress unique (owner_id, word_id, mode),
    constraint fk_learning_progress_word foreign key (word_id) references word (id)
);
