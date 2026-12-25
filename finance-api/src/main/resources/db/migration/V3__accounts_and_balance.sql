CREATE TABLE accounts (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    department_id UUID NOT NULL REFERENCES department(id),
    type VARCHAR(30) NOT NULL CHECK (type IN ('BANK', 'CASH', 'CORPORATE_CARD')),
    currency VARCHAR(3) NOT NULL,
    UNIQUE (id, currency, department_id),
    UNIQUE (id, currency)
);

CREATE INDEX accounts_department_idx ON accounts(department_id);

CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    department_id UUID NOT NULL,
    account_id UUID NOT NULL,
    destination_account_id UUID,
    currency VARCHAR(3) NOT NULL,
    amount NUMERIC NOT NULL CHECK (amount > 0),
    type VARCHAR(20) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE', 'TRANSFER')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT', 'CONFIRMED', 'REVERSED')),
    date DATE NOT NULL,
    author_id UUID NOT NULL REFERENCES users(id),
    reversal_of_id UUID UNIQUE REFERENCES transactions(id),
    FOREIGN KEY (account_id, currency, department_id) REFERENCES accounts(id, currency, department_id),
    FOREIGN KEY (destination_account_id, currency) REFERENCES accounts(id, currency),
    CHECK ((type = 'TRANSFER') = (destination_account_id IS NOT NULL)),
    CHECK (destination_account_id <> account_id)
);

CREATE INDEX transactions_source_idx ON transactions(account_id);
CREATE INDEX transactions_destination_idx ON transactions(destination_account_id);

CREATE VIEW account_balances AS
SELECT account_id, SUM(delta) AS balance
FROM (
    SELECT account_id, CASE WHEN type = 'INCOME' THEN amount ELSE -amount END AS delta
    FROM transactions
    WHERE status = 'CONFIRMED' AND reversal_of_id IS NULL
    UNION ALL
    SELECT destination_account_id, amount
    FROM transactions
    WHERE status = 'CONFIRMED' AND reversal_of_id IS NULL AND type = 'TRANSFER'
) movements
GROUP BY account_id;
