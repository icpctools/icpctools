package org.icpc.tools.contest.model.internal;

import java.util.List;

import org.icpc.tools.contest.model.IContest;

public abstract class TimedEvent extends ContestObject {
	private static final String CONTEST_TIME = "contest_time";
	private static final String TIME = "time";

	protected long contestTime = Long.MIN_VALUE;
	protected long time = Long.MIN_VALUE;

	public TimedEvent() {
		super();
	}

	public TimedEvent(String id) {
		super(id);
	}

	public long getContestTime() {
		return contestTime;
	}

	public long getTime() {
		return time;
	}

	@Override
	protected boolean addImpl(String name, Object value) throws Exception {
		if (CONTEST_TIME.equals(name)) {
			contestTime = parseRelativeTime(value);
			return true;
		} else if (TIME.equals(name)) {
			time = parseTimestamp(value);
			return true;
		}
		return false;
	}

	@Override
	protected void getProperties(Properties props) {
		if (contestTime != Long.MIN_VALUE)
			props.addRelativeTime(CONTEST_TIME, contestTime);
		if (time != Long.MIN_VALUE)
			props.addTimestamp(TIME, time);
	}

	@Override
	public List<String> validate(IContest c) {
		List<String> errors = super.validate(c);

		if (contestTime == Long.MIN_VALUE)
			errors.add("Invalid contest time " + contestTime);

		if (time == Long.MIN_VALUE)
			errors.add("Invalid time " + time);

		return errors;
	}
}