-- Дата последнего отправленного напоминания: чтобы не слать письмо дважды в один день
ALTER TABLE profiles ADD COLUMN last_reminder_date DATE;
