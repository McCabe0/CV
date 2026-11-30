-- Jobs and qualifications are entered one by one, so the free text becomes optional: a summary of experience
-- once there is a job, and education as text once there is a qualification. Profiles saved before keep theirs.
ALTER TABLE user_profiles ALTER COLUMN experience DROP NOT NULL;
ALTER TABLE user_profiles ALTER COLUMN education DROP NOT NULL;
ALTER TABLE user_profiles ADD COLUMN education_history_json TEXT NOT NULL DEFAULT '[]';
