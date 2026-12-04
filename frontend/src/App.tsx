import { useEffect, useRef } from "react";
import { BriefingPanel } from "./components/BriefingPanel";
import { CratePanel } from "./components/CratePanel";
import { DiggingLog } from "./components/DiggingLog";
import { EmptyState } from "./components/EmptyState";
import { EnergyCurvePanel } from "./components/EnergyCurvePanel";
import { SavedCrates } from "./components/SavedCrates";
import { DEFAULT_BRIEF } from "./domain/catalog";
import type { Brief, StoredCrate } from "./domain/types";
import { useCrateSession } from "./hooks/useCrateSession";
import { useLocalStorage } from "./hooks/useLocalStorage";

export function App() {
  const [brief, setBrief] = useLocalStorage<Brief>("crate.brief", DEFAULT_BRIEF);
  const [saved, setSaved] = useLocalStorage<StoredCrate[]>("crate.saved", []);
  const session = useCrateSession(brief);
  const output = useRef<HTMLDivElement>(null);
  const generating = session.activity.kind === "generating";

  useEffect(() => {
    if (generating) output.current?.scrollIntoView({ behavior: "smooth", block: "start" });
  }, [generating]);

  return (
    <>
      <header className="band head">
        <div className="wrap">
          <h1>Crate<b>.</b></h1>
          <p className="lede">
            Descreva a sensação, desenhe a energia do set, dê referências: o Claude pesquisa faixas na web e o motor de set
            coloca tudo na ordem certa.
          </p>
        </div>
      </header>

      <section className="band tight">
        <div className="wrap grid">
          <BriefingPanel brief={brief} onChange={setBrief} />
          <EnergyCurvePanel brief={brief} tracks={session.crate?.tracks ?? []} busy={session.activity.kind !== "idle"}
            status={session.status} onChange={setBrief} onGenerate={session.generate} onCancel={session.cancel} />
        </div>
      </section>

      <section className="band tight">
        <div className="wrap" ref={output}>
          {generating ? (
            <DiggingLog lines={session.log} />
          ) : session.crate ? (
            <CratePanel crate={session.crate} activity={session.activity} onReplace={session.replace}
              onRemove={session.remove}
              onSave={() => session.crate && setSaved((list) => [{ ...session.crate!, id: Date.now() }, ...list].slice(0, 30))} />
          ) : (
            <EmptyState onPick={(mood) => setBrief({ ...brief, mood })} />
          )}
          <SavedCrates crates={saved} onOpen={session.setCrate}
            onDelete={(id) => setSaved((list) => list.filter((c) => c.id !== id))} />
        </div>
      </section>
    </>
  );
}
