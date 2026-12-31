-- Ce que les bots ont relevé en jouant (EMU129-159) : une ligne par anomalie, comptée quand elle revient.
CREATE TABLE bot_anomalies (
    kind          VARCHAR(40)   NOT NULL,
    subject       VARCHAR(400)  NOT NULL,
    summary       TEXT          NOT NULL,
    journal       TEXT          NOT NULL,
    first_seen    BIGINT        NOT NULL,
    last_seen     BIGINT        NOT NULL,
    occurrences   BIGINT        NOT NULL,
    ticket        VARCHAR(40),
    ticket_opened BOOLEAN       NOT NULL,
    reported_at   BIGINT        NOT NULL,
    PRIMARY KEY (kind, subject)
);
