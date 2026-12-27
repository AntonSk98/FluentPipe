CREATE TABLE IF NOT EXISTS generated_word_card
(
    id                    blob         not null primary key,
    inspiration_word_id   blob         not null,
    word_card_id          blob         not null,
    created_at            timestamp    not null,
    constraint fk_generated_card_inspiration_word foreign key (inspiration_word_id) references word (id),
    constraint fk_generated_card_word_card foreign key (word_card_id) references word_card (id)
);

CREATE INDEX IF NOT EXISTS idx_generated_word_card_created_at
    ON generated_word_card (created_at);
