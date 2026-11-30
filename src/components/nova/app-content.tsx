import { useRef, useState } from "react";
import {
  ArrowDownToLine,
  ArrowLeft,
  ArrowRight,
  Search,
  Plus,
  Folder,
  FileText,
  LayoutGrid,
  List,
  ChevronRight,
  Upload,
  Globe,
  ShieldCheck,
  Cpu,
  HardDrive,
  Image,
  Check,
  Monitor,
  ExternalLink,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { apps, apkStatus, type AppId } from "@/lib/nova";
import wallpaper from "@/assets/nova-wallpaper.jpg";

export type SessionFile = { name: string; folder: string; size: string; file?: File };
export const initialFiles: SessionFile[] = [
  { name: "Documents", folder: "Home", size: "Folder" },
  { name: "Downloads", folder: "Home", size: "Folder" },
  { name: "Pictures", folder: "Home", size: "Folder" },
  { name: "Projects", folder: "Home", size: "Folder" },
  { name: "Welcome to NOVA.txt", folder: "Home", size: "1 KB" },
  { name: "Aurora.jpg", folder: "Pictures", size: "Wallpaper" },
];
export function AppContent({
  app,
  files,
  setFiles,
  open,
  windowCount,
}: {
  app: AppId;
  files: SessionFile[];
  setFiles: React.Dispatch<React.SetStateAction<SessionFile[]>>;
  open: (id: AppId) => void;
  windowCount: number;
}) {
  const [folder, setFolder] = useState("Home");
  const [search, setSearch] = useState("");
  const [list, setList] = useState(false);
  const [selected, setSelected] = useState("");
  const [note, setNote] = useState("");
  const [address, setAddress] = useState("");
  const [command, setCommand] = useState("");
  const [output, setOutput] = useState(
    "NOVA shell · browser session\nType help to see available commands.",
  );
  const [calc, setCalc] = useState("0");
  const [operand, setOperand] = useState<number | null>(null);
  const [operation, setOperation] = useState("");
  const [fresh, setFresh] = useState(false);
  const [settingTab, setSettingTab] = useState("Appearance");
  const [notice, setNotice] = useState("");
  const input = useRef<HTMLInputElement>(null);
  const download = (name: string, value: Blob) => {
    const url = URL.createObjectURL(value);
    const a = document.createElement("a");
    a.href = url;
    a.download = name;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  };
  if (app === "files")
    return (
      <div className="files-app">
        <aside className="file-sidebar">
          <span className="sidebar-label">FAVORITES</span>
          {["Home", "Documents", "Downloads", "Pictures", "Projects"].map((item) => (
            <Button
              key={item}
              variant="ghost"
              className={`sidebar-item ${folder === item ? "selected" : ""}`}
              onClick={() => {
                setFolder(item);
                setSelected("");
              }}
            >
              {item === "Home" ? <HardDrive /> : <Folder />}
              {item}
            </Button>
          ))}
          <div className="sidebar-bottom">
            <ShieldCheck size={16} />
            <span>Session storage</span>
          </div>
        </aside>
        <section className="file-main">
          <div className="file-toolbar">
            <Button
              variant="ghost"
              size="icon"
              title="Back to home"
              onClick={() => setFolder("Home")}
            >
              <ArrowLeft />
            </Button>
            <ChevronRight size={14} />
            <span>{folder}</span>
            <div className="toolbar-spacer" />
            <Button
              variant="ghost"
              size="icon"
              title="Import files"
              onClick={() => input.current?.click()}
            >
              <Upload />
            </Button>
            <Button
              variant="ghost"
              size="icon"
              title="New folder"
              onClick={() => {
                const name = window.prompt("Folder name");
                if (name?.trim())
                  setFiles((prev) => [...prev, { name: name.trim(), folder, size: "Folder" }]);
              }}
            >
              <Plus />
            </Button>
            <Button
              variant="ghost"
              size="icon"
              title={list ? "Grid view" : "List view"}
              onClick={() => setList(!list)}
            >
              {list ? <LayoutGrid /> : <List />}
            </Button>
          </div>
          <input
            ref={input}
            type="file"
            multiple
            hidden
            onChange={(e) => {
              const imported = Array.from(e.target.files ?? []);
              setFiles((prev) => [
                ...prev,
                ...imported.map((file) => ({
                  name: file.name,
                  folder,
                  size: `${(file.size / 1024).toFixed(1)} KB`,
                  file,
                })),
              ]);
            }}
          />
          <div className="file-heading">
            <div>
              <h2>{folder === "Home" ? "Your space, organized." : folder}</h2>
              <p>{folder === "Home" ? "A little room for everything." : "Current session"}</p>
            </div>
            <label className="file-search">
              <Search size={15} />
              <input
                aria-label="Search files"
                placeholder="Search files"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </label>
          </div>
          <div className={`file-grid ${list ? "list-view" : ""}`}>
            {files
              .filter(
                (f) => f.folder === folder && f.name.toLowerCase().includes(search.toLowerCase()),
              )
              .map((f, i) => (
                <Button
                  variant="ghost"
                  className={`file-item ${selected === f.name ? "file-selected" : ""}`}
                  key={`${f.name}-${i}`}
                  onClick={() => {
                    setSelected(f.name);
                    if (f.size === "Folder") setFolder(f.name);
                    else if (f.name.endsWith(".apk")) setNotice(apkStatus(f.name));
                    else if (f.file) download(f.name, f.file);
                    else if (f.name === "Aurora.jpg") open("gallery");
                    else open("notes");
                  }}
                >
                  {f.size === "Folder" ? (
                    <Folder className="folder-art" fill="currentColor" strokeWidth={1.2} />
                  ) : f.name.endsWith(".jpg") ? (
                    <Image className="document-art" />
                  ) : (
                    <FileText className="document-art" />
                  )}
                  <span>{f.name}</span>
                  <small>{f.size}</small>
                </Button>
              ))}
          </div>
          {notice && <p className="app-notice">{notice}</p>}
          <footer className="file-status">
            <span>{files.filter((f) => f.folder === folder).length} items</span>
            <span>Files stay in this session</span>
          </footer>
        </section>
      </div>
    );
  if (app === "notes")
    return (
      <div className="notes-app">
        <div className="app-toolbar">
          <span>
            <span className="status-dot" /> Untitled note
          </span>
          <Button
            variant="ghost"
            onClick={() => download("NOVA-note.txt", new Blob([note], { type: "text/plain" }))}
          >
            <ArrowDownToLine />
            Export
          </Button>
        </div>
        <textarea
          aria-label="Note"
          placeholder="A fresh page. A new idea…"
          value={note}
          onChange={(e) => setNote(e.target.value)}
        />
        <footer className="file-status">
          <span>{note.split(/\s+/).filter(Boolean).length} words</span>
          <span>Unsaved session note</span>
        </footer>
      </div>
    );
  if (app === "calculator")
    return (
      <div className="calculator-app">
        <div className="calculator-display">
          <small>{operand !== null ? `${operand} ${operation}` : "CALCULATOR"}</small>
          <output>{calc}</output>
        </div>
        <div className="calculator-grid">
          {[
            "AC",
            "±",
            "%",
            "÷",
            "7",
            "8",
            "9",
            "×",
            "4",
            "5",
            "6",
            "−",
            "1",
            "2",
            "3",
            "+",
            "0",
            ".",
            "⌫",
            "=",
          ].map((key) => (
            <Button
              variant={["÷", "×", "−", "+", "="].includes(key) ? "default" : "secondary"}
              key={key}
              onClick={() => {
                if (key === "AC") {
                  setCalc("0");
                  setOperand(null);
                  setOperation("");
                } else if (key === "±") setCalc(String(-Number(calc)));
                else if (key === "%") setCalc(String(Number(calc) / 100));
                else if (key === "⌫") setCalc(calc.slice(0, -1) || "0");
                else if (["÷", "×", "−", "+"].includes(key)) {
                  setOperand(Number(calc));
                  setOperation(key);
                  setFresh(true);
                } else if (key === "=") {
                  if (operand !== null) {
                    const n = Number(calc);
                    const result =
                      operation === "+"
                        ? operand + n
                        : operation === "−"
                          ? operand - n
                          : operation === "×"
                            ? operand * n
                            : n === 0
                              ? NaN
                              : operand / n;
                    setCalc(
                      Number.isFinite(result) ? String(Number(result.toPrecision(12))) : "Error",
                    );
                    setOperand(null);
                    setFresh(true);
                  }
                } else {
                  setCalc((prev) =>
                    fresh || prev === "0" || prev === "Error"
                      ? key === "."
                        ? "0."
                        : key
                      : key === "." && prev.includes(".")
                        ? prev
                        : prev + key,
                  );
                  setFresh(false);
                }
              }}
            >
              {key}
            </Button>
          ))}
        </div>
      </div>
    );
  if (app === "browser")
    return (
      <div className="browser-app">
        <form
          className="browser-address"
          onSubmit={(e) => {
            e.preventDefault();
            const url = address.startsWith("https://") ? address : `https://${address}`;
            try {
              const parsed = new URL(url);
              if (parsed.protocol === "https:")
                window.open(parsed.href, "_blank", "noopener,noreferrer");
            } catch {
              setNotice("Enter a valid HTTPS address.");
            }
          }}
        >
          <Globe size={16} />
          <input
            aria-label="Website address"
            placeholder="Enter a website address"
            value={address}
            onChange={(e) => setAddress(e.target.value)}
          />
          <Button variant="ghost" size="icon" title="Open website">
            <ArrowRight />
          </Button>
        </form>
        <div className="browser-start">
          <Globe size={48} />
          <h2>A window to the world.</h2>
          <p>Open a website in your device’s browser.</p>
          <div className="bookmark-row">
            {["wikipedia.org", "github.com", "developer.android.com"].map((url) => (
              <Button key={url} variant="secondary" asChild>
                <a href={`https://${url}`} target="_blank" rel="noreferrer">
                  {url.split(".")[0]}
                  <ExternalLink />
                </a>
              </Button>
            ))}
          </div>
          {notice && <p>{notice}</p>}
        </div>
      </div>
    );
  if (app === "gallery")
    return (
      <div className="gallery-app">
        <img src={wallpaper} alt="Aurora over an Icelandic mountain lake" />
        <div className="app-toolbar">
          <span>Aurora · NOVA collection</span>
          <Button variant="ghost" asChild>
            <a href={wallpaper} download="NOVA-aurora.jpg">
              <ArrowDownToLine />
              Download
            </a>
          </Button>
        </div>
      </div>
    );
  if (app === "terminal")
    return (
      <div className="terminal-app">
        <pre>{output}</pre>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            const response =
              command === "help"
                ? "help · date · ls · whoami · clear\nThis shell does not execute host OS commands."
                : command === "date"
                  ? new Date().toString()
                  : command === "ls"
                    ? files.map((f) => f.name).join("\n")
                    : command === "whoami"
                      ? "Explorer · browser session"
                      : `Command not found: ${command}`;
            setOutput(command === "clear" ? "" : `${output}\n› ${command}\n${response}`);
            setCommand("");
          }}
        >
          <span>explorer@nova ~ ›</span>
          <input
            aria-label="Terminal command"
            value={command}
            onChange={(e) => setCommand(e.target.value)}
            autoComplete="off"
          />
        </form>
      </div>
    );
  if (app === "settings")
    return (
      <div className="settings-app">
        <nav>
          {["Appearance", "About NOVA", "Privacy"].map((tab) => (
            <Button
              key={tab}
              variant="ghost"
              className={settingTab === tab ? "selected" : ""}
              onClick={() => setSettingTab(tab)}
            >
              {tab}
            </Button>
          ))}
        </nav>
        <section>
          {settingTab === "Appearance" ? (
            <>
              <h2>Make it your own.</h2>
              <p>Aurora · Default wallpaper</p>
              <img className="wallpaper-preview" src={wallpaper} alt="Current Aurora wallpaper" />
              <label className="setting-row">
                Reduce motion
                <input
                  type="checkbox"
                  onChange={(e) =>
                    document.documentElement.classList.toggle("reduce-motion", e.target.checked)
                  }
                />
              </label>
              <label className="setting-row">
                Compact desktop icons
                <input
                  type="checkbox"
                  onChange={(e) =>
                    document.documentElement.classList.toggle("compact-icons", e.target.checked)
                  }
                />
              </label>
            </>
          ) : settingTab === "About NOVA" ? (
            <>
              <div className="about-logo">N</div>
              <h2>NOVA OS</h2>
              <p>Web desktop · Foundation edition 0.1</p>
              <p>
                Native Android guest execution, APK installation and hardware telemetry are not
                available in this web edition.
              </p>
              <p>Designed for touch. Built to explore.</p>
            </>
          ) : (
            <>
              <ShieldCheck size={36} />
              <h2>Your session is yours.</h2>
              <p>
                Imported files and notes are held in this browser session. They are not uploaded.
                Export your work before closing or refreshing.
              </p>
              <p>No user accounts, remote AI provider or Android guest is connected.</p>
            </>
          )}
        </section>
      </div>
    );
  if (app === "monitor")
    return (
      <div className="information-app">
        <ActivityHeader />
        <h2>Session overview</h2>
        <div className="metric-row">
          <div>
            <Monitor />
            <strong>{windowCount}</strong>
            <span>Open web windows</span>
          </div>
          <div>
            <Folder />
            <strong>{files.length}</strong>
            <span>Session items</span>
          </div>
        </div>
        <div className="info-row">
          <Cpu />
          <span>Host CPU & memory</span>
          <small>Unavailable to this browser</small>
        </div>
        <div className="info-row">
          <HardDrive />
          <span>Android guest</span>
          <small>Not connected</small>
        </div>
      </div>
    );
  if (app === "manager")
    return (
      <div className="information-app">
        <h2>Your applications</h2>
        <p>NOVA web applications</p>
        <div className="manager-grid">
          {apps.map((a) => (
            <Button key={a.id} variant="ghost" onClick={() => open(a.id)}>
              <a.icon />
              <span>{a.name}</span>
              <ChevronRight />
            </Button>
          ))}
        </div>
        <div className="app-notice">
          Android guest unavailable. APK installation and isolated Android instances are not
          supported in this edition.
        </div>
      </div>
    );
  return (
    <div className="information-app assistant-app">
      <div className="assistant-symbol">✦</div>
      <h2>A little intelligence. A lot of possibility.</h2>
      <p>NOVA AI</p>
      <div className="app-notice">
        No AI provider is connected. No messages or files will be sent.
      </div>
      <Button variant="secondary" onClick={() => open("settings")}>
        Open settings
        <ArrowRight />
      </Button>
    </div>
  );
}
function ActivityHeader() {
  return (
    <span className="eyebrow">
      <Check size={14} /> LIVE SESSION
    </span>
  );
}
