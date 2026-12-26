-- Remove legacy AI-owned words before their cards to preserve the foreign key.
DELETE FROM word
WHERE word_card_id IN (SELECT id FROM word_card WHERE owner_id = 'ai');

DELETE FROM word_card
WHERE owner_id = 'ai';
