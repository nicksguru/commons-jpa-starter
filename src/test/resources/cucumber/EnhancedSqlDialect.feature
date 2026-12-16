Feature: EnhancedSqlDialect
  EnhancedSqlDialect wrapper methods should embed validated column, sequence and time zone literals into the raw
  SQL templates, rejecting injections instead of formatting them

  Scenario: Next sequence value SQL accepts valid identifiers
    Given the PostgreSQL SQL dialect
    When the next sequence value SQL is created for sequence "my_sequence"
    Then no exception should be thrown
    And the produced SQL should be "SELECT nextval('my_sequence')"
    When the next sequence value SQL is created for sequence "schema.my_sequence"
    Then no exception should be thrown
    And the produced SQL should be "SELECT nextval('schema.my_sequence')"

  Scenario Outline: Next sequence value SQL rejects injections
    Given the PostgreSQL SQL dialect
    When the next sequence value SQL is created for sequence <sequenceName>
    Then IllegalArgumentException should be thrown
    Examples:
      | sequenceName           |
      | "my_seq; DROP TABLE x" |
      | "my_seq'"              |
      | "9seq"                 |
      | "my-seq"               |
      | "null"                 |

  Scenario: Timestamp-to-date SQL accepts valid column and time zone
    Given the PostgreSQL SQL dialect
    When the timestamp-to-date SQL is created for column "created_at" and time zone "Europe/Paris"
    Then no exception should be thrown
    And the produced SQL should be "DATE(created_at AT TIME ZONE 'Europe/Paris')"
    When the timestamp-to-date SQL is created for column "created_at" and time zone "+05:30"
    Then no exception should be thrown
    And the produced SQL should be "DATE(created_at AT TIME ZONE '+05:30')"
    When the timestamp-to-date-as-date-range SQL is created for column "created_at" and time zone "Europe/Paris"
    Then no exception should be thrown
    And the produced SQL should be "DATE(created_at AT TIME ZONE 'Europe/Paris') BETWEEN ? AND ?"
    When the timestamp-to-date beginning-of-week SQL is created for column "created_at" and time zone "UTC"
    Then no exception should be thrown
    And the produced SQL should be "DATE(DATE_TRUNC('week', created_at AT TIME ZONE 'UTC'))"

  Scenario Outline: Timestamp-to-date SQL rejects injections
    Given the PostgreSQL SQL dialect
    When the timestamp-to-date SQL is created for column <column> and time zone <timeZone>
    Then IllegalArgumentException should be thrown
    Examples:
      | column                      | timeZone                      |
      | "created_at; DROP TABLE x"  | "UTC"                         |
      | "created_at'"               | "UTC"                         |
      | "created_at"                | "Europe/Paris'; DROP TABLE x" |
      | "created_at"                | "not a zone"                  |
      | "created_at"                | "null"                        |
      | "null"                      | "UTC"                         |
