import {
  boolean,
  date,
  index,
  integer,
  jsonb,
  numeric,
  pgTable,
  text,
  timestamp,
  uniqueIndex,
  uuid,
  varchar,
} from "drizzle-orm/pg-core";

export type BackupPayload = {
  version: 1;
  app: string;
  exportedAt: string;
  email: string;
  days: Array<{
    date: string;
    status: string;
    workplace: string;
    overtime: number;
    tardy: number;
    note: string;
  }>;
  entries: Array<{
    date: string;
    kind: string;
    category: string;
    amount: number;
    note: string;
  }>;
};

export const users = pgTable("users", {
  id: uuid("id").defaultRandom().primaryKey(),
  email: varchar("email", { length: 190 }).notNull().unique(),
  name: varchar("name", { length: 120 }).notNull().default(""),
  pro: boolean("pro").notNull().default(false),
  createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
});

export const days = pgTable(
  "days",
  {
    id: uuid("id").defaultRandom().primaryKey(),
    userId: uuid("user_id")
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    day: date("day").notNull(),
    status: varchar("status", { length: 16 }).notNull().default("clear"),
    workplace: varchar("workplace", { length: 16 }).notNull().default("office"),
    overtime: numeric("overtime", { precision: 5, scale: 2 })
      .notNull()
      .default("0"),
    tardy: integer("tardy").notNull().default(0),
    note: text("note").notNull().default(""),
    updatedAt: timestamp("updated_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    uniqueIndex("days_user_day_uq").on(t.userId, t.day),
    index("days_user_idx").on(t.userId),
  ],
);

export const entries = pgTable(
  "entries",
  {
    id: uuid("id").defaultRandom().primaryKey(),
    userId: uuid("user_id")
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    day: date("day").notNull(),
    kind: varchar("kind", { length: 8 }).notNull().default("expense"),
    category: varchar("category", { length: 32 }).notNull().default("Other"),
    amount: numeric("amount", { precision: 12, scale: 2 }).notNull().default("0"),
    note: text("note").notNull().default(""),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index("entries_user_day_idx").on(t.userId, t.day)],
);

export const backups = pgTable(
  "backups",
  {
    id: uuid("id").defaultRandom().primaryKey(),
    userId: uuid("user_id")
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    label: varchar("label", { length: 120 }).notNull().default(""),
    dayCount: integer("day_count").notNull().default(0),
    entryCount: integer("entry_count").notNull().default(0),
    payload: jsonb("payload").$type<BackupPayload>().notNull(),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index("backups_user_idx").on(t.userId)],
);
