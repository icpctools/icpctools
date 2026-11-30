package org.icpc.tools.resolver;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import org.icpc.tools.contest.Trace;
import org.icpc.tools.contest.model.ContestUtil;
import org.icpc.tools.contest.model.IAward;
import org.icpc.tools.contest.model.IContestObject;
import org.icpc.tools.contest.model.IResolveInfo;
import org.icpc.tools.contest.model.ITeam;
import org.icpc.tools.contest.model.internal.Contest;
import org.icpc.tools.contest.model.internal.Judgement;
import org.icpc.tools.contest.model.internal.ResolverPresentation;
import org.icpc.tools.contest.model.internal.ResolverSelection;
import org.icpc.tools.contest.model.resolver.ResolutionControl;
import org.icpc.tools.contest.model.resolver.ResolutionControl.IResolutionListener;
import org.icpc.tools.contest.model.resolver.ResolutionUtil.PauseStep;
import org.icpc.tools.contest.model.resolver.ResolutionUtil.ResolutionStep;
import org.icpc.tools.presentation.contest.internal.AbstractICPCPresentation;
import org.icpc.tools.presentation.contest.internal.ICPCFont;
import org.icpc.tools.presentation.contest.internal.TextHelper;
import org.icpc.tools.presentation.contest.internal.presentations.BrandingPresentation;
import org.icpc.tools.presentation.contest.internal.presentations.MessagePresentation;
import org.icpc.tools.presentation.contest.internal.presentations.StaticLogoPresentation;
import org.icpc.tools.presentation.contest.internal.presentations.resolver.JudgePresentation2;
import org.icpc.tools.presentation.contest.internal.presentations.resolver.OrgsPresentation;
import org.icpc.tools.presentation.contest.internal.presentations.resolver.SplashPresentation;
import org.icpc.tools.presentation.contest.internal.presentations.resolver.TeamAwardPresentation;
import org.icpc.tools.presentation.contest.internal.presentations.resolver.TeamListPhotoPresentation;
import org.icpc.tools.presentation.contest.internal.presentations.resolver.TeamListPresentation;
import org.icpc.tools.presentation.contest.internal.presentations.resolver.TeamLogoPresentation;
import org.icpc.tools.presentation.contest.internal.scoreboard.ScoreboardPresentation;
import org.icpc.tools.presentation.core.Presentation;
import org.icpc.tools.presentation.core.PresentationWindow;
import org.icpc.tools.presentation.core.Transition;
import org.icpc.tools.presentation.core.transition.DirectionalTransition.Direction;
import org.icpc.tools.presentation.core.transition.PushTransition;

/**
 * A Resolver contains two types of Presentations: a "ScoreboardPresentation", which is a grid
 * showing teams and the problems they've solved; and a "TeamAwardPresentation", which is a
 * separate display showing a picture of the team (if available) along with a list of the award(s)
 * they've earned. The Resolver displays the ProblemsPresentation by default while it goes through
 * the "resolve" process, then switches to an appropriate TeamAwardPresentation each time a team
 * arrives at the point in the process where they should receive their award. A Resolver also
 * optionally (and by default) contains a third "SplashPresentation" which is displayed on startup.
 */
public class ResolverUI {
	public static interface ClickListener {
		public void clicked(int num);

		public void scroll(boolean pause);

		public void speedFactor(double d);

		public void scrollSpeedFactor(double d);

		public void swap();
	}

	private static enum Action {
		FORWARD, REVERSE, FAST_FORWARD, FAST_REVERSE, BEGIN
	}

	public static enum Screen {
		MAIN, TEAM, SIDE, ORG
	}

	public static class ContestStateStep implements ResolutionStep {
		public Contest contest;

		public ContestStateStep(Contest contest) {
			this.contest = contest;
		}

		@Override
		public String toString() {
			return "Change contest state";
		}
	}

	private static final String[] MESSAGES = new String[] { "John, click me!", "I'm waiting for you...",
			"To pause dramatic; to click divine", "CLICK ME PLEASE!", "Are you still there?",
			"Loading, please wait... (just kidding - click me)", "DO NOT TOUCH ANYTHING! (also just kidding)",
			"I dozed off.... did you?", "Anybody out there? If so, please click!", "Hello.......?",
			"Gimme a C! Gimme a L! Or maybe just a click..." };
	private Font messageFont;
	private int messageNum;

	private ResolutionControl control;
	private boolean isPresenter;
	private Screen screen = Screen.MAIN;
	private boolean showInfo;
	private boolean showHelp;
	private int advanceLineRow;
	private boolean pauseScroll = false;

	private ClickListener listener;

	private List<ResolutionStep> steps = new ArrayList<>();

	private PresentationWindow window;
	private AbstractICPCPresentation splashPresentation;
	private ScoreboardPresentation scoreboardPresentation;
	private TeamAwardPresentation awardPresentation;
	private TeamLogoPresentation teamLogoPresentation;
	private TeamListPresentation teamListPresentation;
	private TeamListPhotoPresentation teamListPhotoPresentation;
	private MessagePresentation messagePresentation;
	private JudgePresentation2 judgePresentation;
	private StaticLogoPresentation logoPresentation;
	private OrgsPresentation orgPresentation;
	private Presentation currentPresentation;

	private long lastClickTime = -1;
	private Thread thread;
	private int firstStep = -1;
	private boolean active = true;
	private Contest contest;
	private String lastScrollTeamId;

	public ResolverUI(boolean showInfo, boolean isPresenter, Screen screen, ClickListener listener) {
		this.showInfo = showInfo;
		this.isPresenter = isPresenter;
		this.screen = screen;
		if (screen == null)
			this.screen = Screen.MAIN;
		this.listener = listener;
	}

	public void setup(List<ResolutionStep> steps) {
		this.steps = steps;

		contest = getInitialContest();
		if (contest == null)
			throw new IllegalArgumentException("No contest to resolve");

		IResolveInfo resolveInfo = contest.getResolveInfo();
		if (resolveInfo != null) {
			if (!Double.isNaN(resolveInfo.getSpeedFactor()))
				setSpeedFactor(resolveInfo.getSpeedFactor());

			if (!Double.isNaN(resolveInfo.getScrollSpeedFactor()))
				setScrollSpeedFactor(resolveInfo.getScrollSpeedFactor());

			if (resolveInfo.getClicks() >= 0)
				firstStep = resolveInfo.getClicks() % 1000 + 1000;
		}

		control = new ResolutionControl(steps);
		control.addListener(new IResolutionListener() {
			@Override
			public void toPause(int pause, boolean includeDelays) {
				if (listener == null)
					return;

				if (!includeDelays)
					listener.clicked(pause + 1000);
				else
					listener.clicked(pause);
			}

			@Override
			public void step(ResolutionStep step, boolean forward) {
				processStep(step, forward);
			}

			@Override
			public void atPause(int pause) {
				// ignore
			}
		});
	}

	public void moveTo(int pause2) {
		// if thread is still running, ignore
		if (thread != null || messageFont == null)
			return;

		// fire off a new thread to handle the click
		thread = new Thread("Resolver") {
			@Override
			public void run() {
				moveToImpl(pause2);
				thread = null;
			}
		};
		thread.setDaemon(true);
		thread.start();
	}

	private void moveToImpl(int pause2) {
		int pause = pause2;
		int currentPause = control.getCurrentPause();
		Trace.trace(Trace.INFO, "Move to: " + currentPause + " -> " + pause);

		boolean includeDelays = true;
		if (pause > 999) {
			pause -= 1000;
			includeDelays = false;
		} else if (Math.abs(pause - currentPause) > 1)
			includeDelays = false;

		control.moveToPause(pause, includeDelays);
	}

	public void display(PresentationWindow presWindow) {
		this.window = presWindow;
		if (steps == null || steps.isEmpty())
			throw new IllegalArgumentException("Nothing to resolve");

		ContestUtil.flashPending = false;

		window.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (teamListPresentation == null || !isPresenter || !active)
					return;

				if ('?' == e.getKeyChar()) {
					showHelp = !showHelp;
					return;
				}
				if (KeyEvent.VK_ESCAPE == e.getKeyCode() && !e.isControlDown() && !e.isShiftDown() && showHelp) {
					showHelp = false;
					return;
				}

				if ('r' == e.getKeyChar() || 'R' == e.getKeyChar() || 'b' == e.getKeyChar() || 'B' == e.getKeyChar()
						|| KeyEvent.VK_PAGE_UP == e.getKeyCode())
					processAction(Action.REVERSE);
				else if ('1' == e.getKeyChar())
					processAction(Action.FAST_REVERSE);
				else if ('2' == e.getKeyChar())
					processAction(Action.FAST_FORWARD);
				else if ('0' == e.getKeyChar())
					processAction(Action.BEGIN);
				else if ('+' == e.getKeyChar() || '=' == e.getKeyChar() || KeyEvent.VK_UP == e.getKeyCode())
					setSpeedFactorImpl(control.getSpeedFactor() * 0.8);
				else if ('-' == e.getKeyChar() || '_' == e.getKeyChar() || KeyEvent.VK_DOWN == e.getKeyCode())
					setSpeedFactorImpl(control.getSpeedFactor() * 1.2); // TODO should only affect the
																							// 'current' animation??
				else if ('[' == e.getKeyChar() || '{' == e.getKeyChar())
					setScrollSpeedFactorImpl(control.getScrollSpeedFactor() * 0.8);
				else if (']' == e.getKeyChar() || '}' == e.getKeyChar())
					setScrollSpeedFactorImpl(control.getScrollSpeedFactor() * 1.2);
				else if ('j' == e.getKeyChar() || 'J' == e.getKeyChar()) {
					// TODO should reset to what the command line is??
					setSpeedFactorImpl(1.0);
					setScrollSpeedFactorImpl(1.0);
				} else if ('p' == e.getKeyChar()) {
					setScrollPauseImpl(!pauseScroll);
				} else if ('i' == e.getKeyChar())
					scoreboardPresentation.setShowSubmissionInfo(!scoreboardPresentation.getShowSubmissionInfo());
				else if (' ' == e.getKeyChar() || 'f' == e.getKeyChar() || 'F' == e.getKeyChar()
						|| KeyEvent.VK_PAGE_DOWN == e.getKeyCode())
					processAction(Action.FORWARD);
				else if ('s' == e.getKeyChar() && listener != null)
					listener.swap();
			}
		});

		window.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (teamListPresentation == null || !isPresenter || !active)
					return;

				processAction(Action.FORWARD);
			}
		});

		messagePresentation = new MessagePresentation();
		messagePresentation.setContest(contest);

		if (screen == Screen.TEAM || screen == Screen.SIDE || screen == Screen.ORG) {
			logoPresentation = new StaticLogoPresentation();
			splashPresentation = logoPresentation;

			if (screen == Screen.SIDE) {
				teamLogoPresentation = new TeamLogoPresentation();
			}
			if (screen == Screen.ORG) {
				orgPresentation = new OrgsPresentation();
				orgPresentation.setContest(contest);
			}
		} else {
			splashPresentation = new SplashPresentation() {
				@Override
				public void paint(Graphics2D g) {
					super.paint(g);
					paintHook(g);
				}
			};
			splashPresentation.setContest(contest);
		}

		scoreboardPresentation = new ScoreboardPresentation() {
			@Override
			public String getTitle() {
				return null;
			}

			@Override
			public void paint(Graphics2D g) {
				super.paint(g);
				paintHook(g);
			}
		};
		scoreboardPresentation.setScrollToRow(-1);
		scoreboardPresentation.setShowLegend(false);
		if (showInfo)
			scoreboardPresentation.setShowSubmissionInfo(true);
		scoreboardPresentation.setProperty("clockOff");
		scoreboardPresentation.setAdvanceLineRow(advanceLineRow);
		scoreboardPresentation.setContest(contest);

		judgePresentation = new JudgePresentation2() {
			@Override
			public void paint(Graphics2D g) {
				super.paint(g);
				paintHook(g);
			}
		};
		judgePresentation.setProperty("clockOff");
		judgePresentation.setContest(contest);

		awardPresentation = new TeamAwardPresentation() {
			@Override
			public void paint(Graphics2D g) {
				super.paint(g);
				paintHook(g);
			}
		};
		awardPresentation.setSize(window.getSize());
		awardPresentation.setContest(contest);
		awardPresentation.cacheAwards(steps);
		awardPresentation.setShowInfo(showInfo);

		teamListPresentation = new TeamListPresentation() {
			@Override
			public void paint(Graphics2D g) {
				super.paint(g);
				paintHook(g);
			}
		};
		teamListPresentation.setSize(window.getSize());
		teamListPresentation.setContest(contest);

		teamListPhotoPresentation = new TeamListPhotoPresentation() {
			@Override
			public void paint(Graphics2D g) {
				super.paint(g);
				paintHook(g);
			}
		};
		teamListPhotoPresentation.setSize(window.getSize());
		teamListPhotoPresentation.setContest(contest);
		teamListPhotoPresentation.cacheAwards(steps);

		final float dpi = 96;
		float size = (window.getHeight() / 14f) * 36f / dpi;
		messageFont = ICPCFont.deriveFont(Font.PLAIN, size);

		if (firstStep >= 0)
			moveTo(firstStep);
		else
			moveTo(0);
	}

	public void setActive(boolean b, int n) {
		if (b) {
			Direction dir = Direction.LEFT;
			if (n == 0)
				dir = Direction.RIGHT;
			Transition trans = new PushTransition(dir);
			window.setPresentation(trans, currentPresentation);
			// need to wait a tiny bit - otherwise the key listener will catch the current swap key!
			Thread t = new Thread() {
				@Override
				public void run() {
					try {
						Thread.sleep(200);
					} catch (Exception e) {
						// ignore
					}
					active = true;
				}
			};
			t.setDaemon(true);
			t.start();
		} else {
			active = false;
		}
	}

	private String getStatusInfo() {
		StringBuilder sb = new StringBuilder();
		if (thread != null && thread.isAlive())
			sb.append("Processing: ");
		else
			sb.append("Next step: ");

		int n = control.getCurrentStep() + 1;
		while (n < steps.size() && !(steps.get(n) instanceof PauseStep)) {
			n++;
		}

		// what was the previous thing?
		ResolutionStep step = steps.get(n - 1);
		sb.append(step.toString());

		return sb.toString();
	}

	private void paintHook(Graphics2D g) {
		if (showHelp) {
			paintHelpOverlay(g);
			return;
		}
		if (!showInfo)
			return;

		try {
			// show what's next
			String s = getStatusInfo();
			Dimension d = scoreboardPresentation.getSize();
			g.setFont(messageFont);
			FontMetrics fm = g.getFontMetrics();
			g.setComposite(AlphaComposite.SrcOver.derive(0.7f));
			g.setColor(Color.BLACK);
			g.fillRect(0, d.height - fm.getHeight() - 10, d.width, fm.getHeight() + 10);
			g.setComposite(AlphaComposite.SrcOver);
			g.setColor(Color.WHITE);
			TextHelper.drawString(g, s, 10, d.height - fm.getDescent() - 5);

			// poke fun at John
			if (thread != null && thread.isAlive())
				return;

			String user = System.getProperty("user");
			if (user == null || !user.equals("clevenger"))
				return;

			g.setFont(messageFont);
			fm = g.getFontMetrics();
			s = MESSAGES[messageNum];

			g.setComposite(AlphaComposite.SrcOver.derive(0.6f));
			g.setColor(Color.BLACK);
			g.fillRect(0, 0, fm.stringWidth(s) + 20, fm.getAscent() + 20);
			g.setComposite(AlphaComposite.SrcOver);
			g.setColor(Color.WHITE);
			g.drawRect(0, 0, fm.stringWidth(s) + 20, fm.getAscent() + 20);
			g.drawString(s, 10, fm.getAscent() + 10);
		} catch (Exception e) {
			Trace.trace(Trace.ERROR, "Error painting message overlay", e);
		}
	}

	private static final String[][] SHORTCUTS = {
			{ "Space / f / PgDn", "Next step" }, { "r / b / PgUp", "Previous step" },
			{ "2 / 1", "Fast forward / rewind" }, { "0", "Restart from beginning" },
			{ "+ / - / Up / Down", "Faster / slower resolution" }, { "[ / ]", "Slower / faster scrolling" },
			{ "j", "Reset speeds" }, { "p", "Pause / resume scrolling" },
			{ "i", "Toggle submission info" }, { "s", "Swap screens" },
			{ "Ctrl+L / Shift+L", "Dark / light mode" }, { "Ctrl+D", "Toggle debug info" },
			{ "Ctrl+Q / Ctrl+Esc", "Quit" }, { "? / Esc", "Toggle / close help" } };

	private void paintHelpOverlay(Graphics2D g) {
		Dimension d = currentPresentation != null ? currentPresentation.getSize() : window.getSize();
		if (d.width <= 0 || d.height <= 0)
			return;
		boolean light = currentPresentation != null && currentPresentation.isLightMode();
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setComposite(AlphaComposite.SrcOver);
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

			float fs = Math.max(12f, Math.min(22f, d.height / 42f));
			Font titleFont = ICPCFont.getMasterFont().deriveFont(Font.BOLD, fs * 1.3f);
			Font keyFont = ICPCFont.getMasterFont().deriveFont(Font.BOLD, fs * 0.9f);
			Font descFont = ICPCFont.getMasterFont().deriveFont(Font.PLAIN, fs);
			FontMetrics titleFm = g2.getFontMetrics(titleFont), keyFm = g2.getFontMetrics(keyFont), descFm = g2.getFontMetrics(descFont);

			int padX = Math.round(fs * 1.5f), padY = Math.round(fs * 1.1f), colGap = Math.round(fs * 1.1f);
			int rowH = Math.round(descFm.getHeight() * 1.35f), titleGap = Math.round(fs * 0.7f);
			int maxKeyW = 0, maxDescW = 0, count = 0;
			for (String[] row : SHORTCUTS) {
				if (listener == null && "s".equals(row[0]))
					continue;
				maxKeyW = Math.max(maxKeyW, keyFm.stringWidth(row[0]));
				maxDescW = Math.max(maxDescW, descFm.stringWidth(row[1]));
				count++;
			}

			String title = "Keyboard Shortcuts";
			int cardW = Math.max(titleFm.stringWidth(title), maxKeyW + colGap + maxDescW) + padX * 2;
			int cardH = padY * 2 + titleFm.getHeight() + titleGap + count * rowH;
			float scale = Math.min(1f, Math.min(d.width * 0.9f / cardW, d.height * 0.9f / cardH));
			g2.setColor(light ? new Color(255, 255, 255, 140) : new Color(0, 0, 0, 140));
			g2.fillRect(0, 0, d.width, d.height);
			g2.translate((d.width - cardW * scale) / 2.0, (d.height - cardH * scale) / 2.0);
			if (scale < 1f)
				g2.scale(scale, scale);

			int r = Math.round(fs * 0.7f);
			g2.setColor(light ? new Color(250, 251, 253, 242) : new Color(24, 26, 32, 238));
			g2.fillRoundRect(0, 0, cardW, cardH, r, r);
			g2.setColor(light ? new Color(0, 0, 0, 45) : new Color(255, 255, 255, 45));
			g2.drawRoundRect(0, 0, cardW, cardH, r, r);

			g2.setFont(titleFont);
			g2.setColor(light ? Color.BLACK : Color.WHITE);
			g2.drawString(title, (cardW - titleFm.stringWidth(title)) / 2, padY + titleFm.getAscent());

			int y = padY + titleFm.getHeight() + titleGap;
			for (String[] row : SHORTCUTS) {
				if (listener == null && "s".equals(row[0]))
					continue;
				int baseline = y + (rowH - descFm.getHeight()) / 2 + descFm.getAscent();
				g2.setFont(keyFont);
				g2.setColor(light ? new Color(28, 88, 176) : new Color(145, 185, 255));
				g2.drawString(row[0], padX + maxKeyW - keyFm.stringWidth(row[0]), baseline);
				g2.setFont(descFont);
				g2.setColor(light ? new Color(35, 38, 45) : new Color(230, 233, 240));
				g2.drawString(row[1], padX + maxKeyW + colGap, baseline);
				y += rowH;
			}
		} finally {
			g2.dispose();
		}
	}

	public void setIsPresenter(boolean isPresenter) {
		this.isPresenter = isPresenter;
	}

	private void setSpeedFactorImpl(double d) {
		if (listener != null)
			listener.speedFactor(d);

		control.setSpeedFactor(d);
	}

	public void setSpeedFactor(double d) {
		if (control != null) {
			control.setSpeedFactor(d);
		}
	}

	/**
	 * Draw a line on the scoreboard below the given number of rows. Must be called before
	 * display().
	 *
	 * @param row the number of rows above the line, or 0 for no line
	 */
	public void setAdvanceLineRow(int row) {
		advanceLineRow = row;
		if (scoreboardPresentation != null)
			scoreboardPresentation.setAdvanceLineRow(row);
	}

	private void setScrollSpeedFactorImpl(double d) {
		if (listener != null)
			listener.scrollSpeedFactor(d);

		control.setScrollSpeedFactor(d);

		setScrollSpeedFactor(d);
	}

	public void setScrollSpeedFactor(double d) {
		control.setScrollSpeedFactor(d);

		if (teamListPresentation != null)
			teamListPresentation.setScrollSpeed(d);

		if (scoreboardPresentation != null)
			scoreboardPresentation.setScrollSpeed(d);
	}

	private void setScrollPauseImpl(boolean pause) {
		if (pause == pauseScroll)
			return;

		if (listener != null)
			listener.scroll(pause);

		setScrollPause(pause);
	}

	public void setScrollPause(boolean pause) {
		pauseScroll = pause;
		if (teamListPresentation != null)
			teamListPresentation.setScrollPause(pause);

		if (scoreboardPresentation != null)
			scoreboardPresentation.setScrollPause(pause);
	}

	private Contest getInitialContest() {
		int i = 0;
		while (i < steps.size()) {
			ResolutionStep step = steps.get(i++);
			if (step instanceof ContestStateStep)
				return ((ContestStateStep) step).contest;
		}

		return null;
	}

	private int processStep(ResolutionStep step, boolean forward) {
		if (step instanceof ContestStateStep) {
			// do nothing
		} else if (step instanceof Judgement | step instanceof IAward) {
			IContestObject co = (IContestObject) step;
			if (forward) {
				contest.add(co);
			} else {
				contest.remove(co);
			}
		} else if (step instanceof ResolverSelection) {
			ResolverSelection sel = (ResolverSelection) step;
			scoreboardPresentation.setSelectedTeams(sel.getTeamIds(), sel.getSelectType());
			scoreboardPresentation.setSelectedProblem(sel.getProblemId());
			scoreboardPresentation.setSubmissionInfo(sel.subInfo);

			// scroll to new team
			if (sel.getProblemId() == null && sel.getTeamIds() != null && sel.getTeamIds().length == 1) {
				String scrollTeamId = sel.getTeamIds()[0];
				if (lastScrollTeamId == null || !lastScrollTeamId.equals(scrollTeamId)) {
					ITeam team = contest.getTeamById(scrollTeamId);
					int scrollToRow = contest.getOrderOf(team);
					IResolveInfo resolveInfo = contest.getResolveInfo();
					int rowOffset = 0;
					if (resolveInfo != null && resolveInfo.getRowOffset() >= 0)
						rowOffset = resolveInfo.getRowOffset();
					int row = Math.max(0, scrollToRow - scoreboardPresentation.getNumRows() - rowOffset + 3);
					scoreboardPresentation.setScrollToRow(row);
					lastScrollTeamId = scrollTeamId;
				}
			}

			if (orgPresentation != null)
				orgPresentation.setSelectedTeams(sel.getTeamIds(), sel.getSelectType());

			judgePresentation.handleSubmission(sel.submissionId);
			judgePresentation.setSelectedProblem(sel.getProblemId());
			judgePresentation.setSelectedSubmissionId(sel.submissionId);
		} else if (step instanceof ResolverPresentation) {
			ResolverPresentation pstep = (ResolverPresentation) step;
			if (pstep.p == ResolverPresentation.Presentations.SPLASH)
				setPresentation(splashPresentation);
			else if (pstep.p == ResolverPresentation.Presentations.SCOREBOARD) {
				if (pstep.scroll != null) {
					if (pstep.scroll)
						scoreboardPresentation.setScrollToRow(0);
					else {
						scoreboardPresentation
								.setScrollToRow(contest.getOrderedTeams().length - scoreboardPresentation.getNumRows() + 2);
					}
				}

				setPresentation(scoreboardPresentation);
			} else if (pstep.p == ResolverPresentation.Presentations.JUDGE) {
				setPresentation(judgePresentation);

				if (pstep.submissionIds != null)
					judgePresentation.handleSubmissions(pstep.submissionIds);
			} else if (pstep.p == ResolverPresentation.Presentations.TEAM_AWARD) {
				String teamId = pstep.teamId;
				awardPresentation.setTeam(teamId);
				if (teamLogoPresentation != null)
					teamLogoPresentation.setTeam(teamId);

				setPresentation(awardPresentation);
			} else if (pstep.p == ResolverPresentation.Presentations.TEAM_LIST) {
				if (pstep.awardId != null) {
					IAward award = contest.getAwardById(pstep.awardId);
					teamListPresentation.setAward(award);
				}
				if (pstep.scroll != null)
					teamListPresentation.scrollIt(pstep.scroll);
				setPresentation(teamListPresentation);
			} else if (pstep.p == ResolverPresentation.Presentations.TEAM_PHOTOS) {
				if (pstep.awardId != null) {
					IAward award = contest.getAwardById(pstep.awardId);
					teamListPhotoPresentation.setAward(award);
				}
				setPresentation(teamListPhotoPresentation);
			} else if (pstep.p == ResolverPresentation.Presentations.MESSAGE) {
				messagePresentation.setMessage(pstep.message);
				setPresentation(messagePresentation);
			}
		} else {
			Trace.trace(Trace.ERROR, "Unknown resolution step!");
			System.exit(1);
		}
		return -1;
	}

	private void processAction(final Action action) {
		// if user clicks twice within 0.2s (or 0.4s when advancing normally), ignore - it's likely
		// an accidental click
		long now = System.currentTimeMillis();
		if (lastClickTime != -1 && (lastClickTime > now - 200) || (action == Action.FORWARD && lastClickTime > now - 400))
			return;

		lastClickTime = now;

		// if thread is still running, ignore
		if (thread != null)
			return;

		// fire off a new thread to handle the click
		thread = new Thread("Resolver") {
			@Override
			public void run() {
				actionImpl(action);
				thread = null;
			}
		};

		messageNum++;
		messageNum %= MESSAGES.length;

		thread.setDaemon(true);
		thread.start();

		setScrollPauseImpl(false);
	}

	private void actionImpl(Action action) {
		int currentPause = control.getCurrentPause();
		Trace.trace(Trace.INFO, "**Action: " + action.name() + " from " + currentPause + "**");

		if (action == Action.FORWARD || action == Action.FAST_FORWARD)
			control.forward(action == Action.FORWARD);
		else if (action == Action.REVERSE || action == Action.FAST_REVERSE)
			control.rewind(action == Action.REVERSE);
		else if (action == Action.BEGIN)
			control.reset();

		Trace.trace(Trace.INFO, "**Paused at " + currentPause + "**");
	}

	private void setPresentation(Presentation pres) {
		if (currentPresentation == pres)
			return;

		Presentation pres2 = pres;
		if (screen == Screen.TEAM && pres == scoreboardPresentation) {
			pres2 = logoPresentation;
		} else if (screen == Screen.SIDE) {
			if (pres == scoreboardPresentation || pres == judgePresentation)
				pres2 = logoPresentation;
			if (pres == teamListPresentation)
				pres2 = messagePresentation;
			if (pres == teamListPhotoPresentation)
				pres2 = messagePresentation;
			if (pres == awardPresentation)
				pres2 = teamLogoPresentation;
		} else if (screen == Screen.ORG) {
			pres2 = orgPresentation;
		}

		if (currentPresentation == pres2)
			return;

		currentPresentation = pres2;

		try {
			String brand = System.getProperty("ICPC_BRANDING_PRES");
			if (brand == null)
				brand = System.getenv("ICPC_BRANDING_PRES");
			if (brand != null) {
				Class<?> bc = getClass().getClassLoader().loadClass(brand);
				Presentation bp = (Presentation) bc.getDeclaredConstructor().newInstance();
				if (bp != null && bp instanceof BrandingPresentation) {
					BrandingPresentation bp2 = (BrandingPresentation) bp;
					bp2.setContest(contest);
					bp2.setChildPresentation(currentPresentation);
					currentPresentation = bp2;
				}
			}
		} catch (Exception e) {
			Trace.trace(Trace.ERROR, "Error loading branding", e);
		}

		window.setPresentation(currentPresentation);
		// Transition t = new SlidesTransition();
		// long time = System.currentTimeMillis() + 1000;
		// window.setPresentations(time, new Presentation[] { pres2 }, new Transition[] { t });
	}
}
