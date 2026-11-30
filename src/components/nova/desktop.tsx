import { useEffect, useRef, useState } from "react";
import {
  Search,
  Wifi,
  BatteryMedium,
  Bell,
  ChevronUp,
  Layers,
  Minus,
  Square,
  X,
  Maximize2,
  Volume2,
  Bluetooth,
  Sun,
  ArrowRight,
  LockKeyhole,
  Moon,
  Check,
  Grid2X2,
  Settings,
  Power,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { apps, openWindow, visibleWindows, type AppId, type NovaWindow } from "@/lib/nova";
import { AppContent, initialFiles } from "./app-content";
import wallpaper from "@/assets/nova-wallpaper.jpg";

export function Desktop() {
  const [now, setNow] = useState<Date | null>(null);
  const [windows, setWindows] = useState<NovaWindow[]>([
    { id: 1, app: "files", minimized: false, maximized: false, workspace: 1, x: 0, y: 0 },
  ]);
  const [files, setFiles] = useState(initialFiles);
  const [workspace, setWorkspace] = useState(1);
  const [launcher, setLauncher] = useState(false);
  const [query, setQuery] = useState("");
  const [panel, setPanel] = useState<"notifications" | "quick" | "workspaces" | null>(null);
  const [locked, setLocked] = useState(false);
  const [focusMode, setFocusMode] = useState(false);
  const [notifications, setNotifications] = useState(true);
  const [online, setOnline] = useState<boolean | null>(null);
  const [brightness, setBrightness] = useState(100);
  const nextId = useRef(2);
  const drag = useRef<{ id: number; startX: number; startY: number; x: number; y: number } | null>(
    null,
  );
  useEffect(() => {
    const update = () => {
      setNow(new Date());
      setOnline(navigator.onLine);
    };
    update();
    const interval = setInterval(update, 1000);
    window.addEventListener("online", update);
    window.addEventListener("offline", update);
    return () => {
      clearInterval(interval);
      window.removeEventListener("online", update);
      window.removeEventListener("offline", update);
    };
  }, []);
  useEffect(() => {
    const keys = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setLauncher(false);
        setPanel(null);
      }
      if ((e.ctrlKey || e.metaKey) && e.key === "k") {
        e.preventDefault();
        setLauncher((l) => !l);
      }
    };
    window.addEventListener("keydown", keys);
    return () => window.removeEventListener("keydown", keys);
  }, []);
  const open = (app: AppId) => {
    const id = nextId.current++;
    setWindows((prev) => openWindow(prev, app, workspace, id));
    setLauncher(false);
    setPanel(null);
  };
  const updateWindow = (id: number, change: Partial<NovaWindow>) =>
    setWindows((prev) => prev.map((w) => (w.id === id ? { ...w, ...change } : w)));
  const focus = (id: number) =>
    setWindows((prev) => {
      const target = prev.find((w) => w.id === id);
      return target ? [...prev.filter((w) => w.id !== id), target] : prev;
    });
  const togglePanel = (value: typeof panel) => {
    setLauncher(false);
    setPanel(panel === value ? null : value);
  };
  const time =
    now?.toLocaleTimeString("en-US", { hour: "2-digit", minute: "2-digit", hour12: false }) ??
    "—:—";
  const date =
    now?.toLocaleDateString("en-US", { weekday: "long", month: "long", day: "numeric" }) ??
    "NOVA OS";
  const greeting =
    now && now.getHours() >= 17
      ? "Good evening"
      : now && now.getHours() >= 12
        ? "Good afternoon"
        : "Good morning";
  const shown = visibleWindows(windows, workspace);
  return (
    <main
      className="nova-desktop"
      style={{ "--desktop-brightness": `${brightness / 100}` } as React.CSSProperties}
    >
      <img className="desktop-wallpaper" src={wallpaper} alt="" width={1920} height={1088} />
      <header className="system-bar">
        <Button
          variant="ghost"
          className="nova-brand"
          onClick={() => {
            setLauncher(!launcher);
            setPanel(null);
          }}
          title="Open NOVA launcher"
        >
          <span className="nova-mark">N</span>
          <span>
            NOVA <b>OS</b>
          </span>
          <span className="edition">PREVIEW</span>
        </Button>
        <div className="system-center">
          <span className="status-dot" />
          Personal workspace
          <ChevronUp size={12} />
        </div>
        <div className="system-right">
          <span className="top-date">
            {now?.toLocaleDateString("en-US", { month: "short", day: "numeric" })}
          </span>
          <span>{time}</span>
          <Button
            variant="ghost"
            size="icon"
            title="Notifications"
            onClick={() => togglePanel("notifications")}
          >
            <Bell size={15} />
            <span className="notification-dot" />
          </Button>
          <div className="status-controls">
            <Button variant="ghost" title="Quick settings" onClick={() => togglePanel("quick")}>
              <Wifi size={15} />
              <Volume2 size={15} />
              <BatteryMedium size={19} />
            </Button>
          </div>
          <Button
            variant="ghost"
            className="profile-button"
            title="Lock session"
            onClick={() => setLocked(true)}
          >
            E
          </Button>
        </div>
      </header>
      <section className="desktop-content" aria-label="Desktop">
        <div className="desktop-shortcuts">
          {apps
            .filter((a) => ["files", "browser", "manager", "assistant", "settings"].includes(a.id))
            .map((a) => (
              <Button
                variant="ghost"
                key={a.id}
                className="desktop-shortcut"
                onClick={() => open(a.id)}
              >
                <span className={`app-icon ${a.tone}`}>
                  <a.icon strokeWidth={1.7} />
                </span>
                <span>{a.name}</span>
              </Button>
            ))}
        </div>
        <div className="desktop-greeting">
          <span className="eyebrow">YOUR SPACE. YOUR POSSIBILITIES.</span>
          <h1>
            {greeting}, Explorer<span>.</span>
          </h1>
          <p>
            {date}
            <span> · </span>Workspace {workspace}
          </p>
        </div>
        <div className="desktop-widget">
          <div className="widget-heading">
            <span className="tiny-nova">N</span>
            <span>A fresh start</span>
            <span className="status-dot" />
          </div>
          <h2>
            Make room for
            <br />
            what’s next.
          </h2>
          <p>Your ideas have a home here.</p>
          <Button variant="ghost" onClick={() => open("notes")}>
            Create a note
            <ArrowRight size={15} />
          </Button>
          <div className="widget-divider" />
          <div className="widget-footer">
            <span>
              <Layers size={14} />
              Workspace {workspace}
            </span>
            <span>{windows.filter((w) => w.workspace === workspace).length} apps open</span>
          </div>
        </div>
        <div className="desktop-caption">
          <span className="status-dot" />
          NOVA OS<span className="caption-divider">/</span>Foundation edition
          <span className="caption-divider">/</span>0.1
        </div>
        {windows.map((w, i) => {
          const app = apps.find((a) => a.id === w.app);
          if (!app) return null;
          return (
            <section
              key={w.id}
              aria-label={`${app.name} window`}
              hidden={w.minimized || w.workspace !== workspace}
              className={`nova-window ${w.maximized ? "maximized" : ""} ${i === shown.length - 1 ? "focused" : ""}`}
              style={{
                transform: w.maximized
                  ? undefined
                  : `translate(${w.x + (i % 4) * 20}px, ${w.y + (i % 4) * 20}px)`,
                zIndex: 10 + i,
              }}
              onPointerDown={() => focus(w.id)}
            >
              <header
                className="window-titlebar"
                onPointerDown={(e) => {
                  if (
                    (e.target as HTMLElement).closest("button") ||
                    w.maximized ||
                    window.innerWidth < 700
                  )
                    return;
                  drag.current = { id: w.id, startX: e.clientX, startY: e.clientY, x: w.x, y: w.y };
                  e.currentTarget.setPointerCapture(e.pointerId);
                }}
                onPointerMove={(e) => {
                  const d = drag.current;
                  if (!d || d.id !== w.id) return;
                  updateWindow(w.id, {
                    x: Math.max(
                      -window.innerWidth * 0.35,
                      Math.min(window.innerWidth * 0.2, d.x + e.clientX - d.startX),
                    ),
                    y: Math.max(
                      -100,
                      Math.min(window.innerHeight * 0.3, d.y + e.clientY - d.startY),
                    ),
                  });
                }}
                onPointerUp={() => {
                  drag.current = null;
                }}
                onDoubleClick={() => updateWindow(w.id, { maximized: !w.maximized })}
              >
                <span className="window-app-title">
                  <app.icon size={16} />
                  {app.name}
                </span>
                <span className="window-location">NOVA OS</span>
                <div className="window-controls">
                  <Button
                    variant="ghost"
                    size="icon"
                    title={`Minimize ${app.name}`}
                    onClick={() => updateWindow(w.id, { minimized: true })}
                  >
                    <Minus />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon"
                    title={`${w.maximized ? "Restore" : "Maximize"} ${app.name}`}
                    onClick={() => updateWindow(w.id, { maximized: !w.maximized })}
                  >
                    {w.maximized ? <Square /> : <Maximize2 />}
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon"
                    title={`Close ${app.name}`}
                    className="window-close"
                    onClick={() => setWindows((prev) => prev.filter((item) => item.id !== w.id))}
                  >
                    <X />
                  </Button>
                </div>
              </header>
              <div className="window-content">
                <AppContent
                  app={w.app}
                  files={files}
                  setFiles={setFiles}
                  open={open}
                  windowCount={windows.length}
                />
              </div>
            </section>
          );
        })}
      </section>
      {launcher && (
        <section className="launcher popover-surface" aria-label="App launcher">
          <label className="launcher-search">
            <Search size={18} />
            <input
              aria-label="Search applications"
              placeholder="Search your apps…"
              autoFocus
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
            <span>⌘ K</span>
          </label>
          <div className="launcher-heading">
            <h2>Your applications</h2>
            <span>{apps.length} apps</span>
          </div>
          <div className="launcher-grid">
            {apps
              .filter((a) => a.name.toLowerCase().includes(query.toLowerCase()))
              .map((a) => (
                <Button variant="ghost" key={a.id} onClick={() => open(a.id)}>
                  <span className={`app-icon ${a.tone}`}>
                    <a.icon />
                  </span>
                  <span>{a.name}</span>
                </Button>
              ))}
          </div>
          <footer className="launcher-footer">
            <span className="avatar">E</span>
            <div>
              <strong>Explorer</strong>
              <small>Personal workspace</small>
            </div>
            <Button
              variant="ghost"
              size="icon"
              title="Lock desktop"
              onClick={() => {
                setLocked(true);
                setLauncher(false);
              }}
            >
              <LockKeyhole />
            </Button>
          </footer>
        </section>
      )}
      {panel === "notifications" && (
        <section className="notification-panel popover-surface">
          <div className="popover-heading">
            <h2>Notification center</h2>
            <Button
              variant="ghost"
              size="icon"
              title="Clear notifications"
              onClick={() => setNotifications(false)}
            >
              <Check />
            </Button>
          </div>
          <p className="panel-date">{date}</p>
          {notifications ? (
            <div className="notification">
              <span className="tiny-nova">N</span>
              <div>
                <strong>A new beginning.</strong>
                <p>Welcome to your NOVA workspace.</p>
                <small>This session</small>
              </div>
              <Button
                variant="ghost"
                size="icon"
                title="Dismiss notification"
                onClick={() => setNotifications(false)}
              >
                <X />
              </Button>
            </div>
          ) : (
            <div className="empty-notifications">
              <Bell />
              <p>You’re all caught up.</p>
            </div>
          )}
          <Button
            variant="secondary"
            className="focus-toggle"
            onClick={() => setFocusMode(!focusMode)}
          >
            <Moon />
            Focus mode<span>{focusMode ? "On" : "Off"}</span>
          </Button>
        </section>
      )}
      {panel === "quick" && (
        <section className="quick-panel popover-surface">
          <div className="popover-heading">
            <h2>Quick settings</h2>
            <Button
              variant="ghost"
              size="icon"
              title="Open settings"
              onClick={() => open("settings")}
            >
              <Settings />
            </Button>
          </div>
          <div className="quick-grid">
            <div className="quick-tile">
              <Wifi />
              <strong>{online === false ? "Offline" : "Internet"}</strong>
              <small>
                {online === null ? "Checking" : online ? "Browser online" : "No connection"}
              </small>
            </div>
            <div className="quick-tile">
              <Bluetooth />
              <strong>Bluetooth</strong>
              <small>Managed by device</small>
            </div>
            <Button
              variant="secondary"
              className={focusMode ? "quick-tile active" : "quick-tile"}
              onClick={() => setFocusMode(!focusMode)}
            >
              <Moon />
              <strong>Focus</strong>
              <small>{focusMode ? "On" : "Off"}</small>
            </Button>
            <Button
              variant="secondary"
              className="quick-tile"
              onClick={() => {
                setPanel(null);
                setLocked(true);
              }}
            >
              <LockKeyhole />
              <strong>Lock</strong>
              <small>Session screen</small>
            </Button>
          </div>
          <label className="brightness-control">
            <Sun size={18} />
            <input
              aria-label="Wallpaper brightness"
              type="range"
              min="35"
              max="100"
              value={brightness}
              onChange={(e) => setBrightness(Number(e.target.value))}
            />
          </label>
          <div className="quick-footer">
            <BatteryMedium size={18} />
            <span>Battery managed by device</span>
          </div>
        </section>
      )}
      {panel === "workspaces" && (
        <section className="workspace-panel popover-surface">
          <div className="popover-heading">
            <h2>Your workspaces</h2>
            <Layers size={18} />
          </div>
          <div className="workspace-grid">
            {[1, 2, 3].map((value) => (
              <Button
                variant="ghost"
                key={value}
                className={workspace === value ? "workspace-preview active" : "workspace-preview"}
                onClick={() => {
                  setWorkspace(value);
                  setPanel(null);
                }}
              >
                <img src={wallpaper} alt="" />
                <span>
                  Workspace {value}
                  {workspace === value && <Check size={14} />}
                </span>
              </Button>
            ))}
          </div>
        </section>
      )}
      <footer className="desktop-bottom">
        <Button
          variant="ghost"
          className="workspace-switch"
          title="Switch workspace"
          onClick={() => togglePanel("workspaces")}
        >
          <Layers size={16} />
          <span>{workspace}</span>
          <span className="workspace-dot active" />
          <span className="workspace-dot" />
          <span className="workspace-dot" />
        </Button>
        <nav className="dock" aria-label="Application dock">
          <Button
            variant="ghost"
            className={`dock-launcher ${launcher ? "active" : ""}`}
            title="All applications"
            aria-label="All applications"
            onClick={() => {
              setLauncher(!launcher);
              setPanel(null);
            }}
          >
            <Grid2X2 />
          </Button>
          <Button
            variant="ghost"
            className="dock-search"
            title="Search applications"
            aria-label="Search applications"
            onClick={() => {
              setLauncher(true);
              setQuery("");
              setPanel(null);
            }}
          >
            <Search />
          </Button>
          <span className="dock-divider" />
          {apps
            .filter((a) =>
              [
                "files",
                "browser",
                "notes",
                "gallery",
                "terminal",
                "settings",
                "assistant",
              ].includes(a.id),
            )
            .map((a) => {
              const running = windows.filter((w) => w.app === a.id && w.workspace === workspace);
              return (
                <Button
                  variant="ghost"
                  className="dock-app"
                  key={a.id}
                  title={a.name}
                  aria-label={`Open ${a.name}`}
                  onClick={() => {
                    const last = running.at(-1);
                    if (last) {
                      updateWindow(last.id, { minimized: false });
                      focus(last.id);
                    } else open(a.id);
                  }}
                >
                  <span className={`app-icon ${a.tone}`}>
                    <a.icon strokeWidth={1.8} />
                  </span>
                  {running.length > 0 && <span className="running-dot" />}
                </Button>
              );
            })}
          <span className="dock-divider" />
          <Button
            variant="ghost"
            className="dock-app"
            title="App manager"
            onClick={() => open("manager")}
          >
            <span className="app-icon neutral">
              <Layers />
            </span>
          </Button>
        </nav>
        <span className="desktop-bottom-label">A little more you.</span>
      </footer>
      {locked && (
        <section className="lock-screen">
          <img src={wallpaper} alt="" />
          <span className="lock-brand">NOVA OS</span>
          <div>
            <h1>{time}</h1>
            <p>{date}</p>
            <span className="avatar">E</span>
            <h2>Explorer</h2>
            <Button onClick={() => setLocked(false)}>
              Return to workspace
              <ArrowRight />
            </Button>
            <small>Session screen · not password protected</small>
          </div>
        </section>
      )}
    </main>
  );
}
