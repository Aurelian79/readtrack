import { Bot, Sparkles } from "lucide-react";
import { ListPanel, RecommendationPanel, SummaryPanel } from "../components/CommonComponents.jsx";

export default function AiPage({ profile, insights, recommendations, generateInsights, generateRecommendations, summarize, summary }) {
  return (
    <div className="stack">
      <section className="split">
        <div className="panel ai-profile-panel">
          <h2>{profile?.profileName || "Reading Profile"}</h2>
          <p className="muted">{profile?.description || "Not enough reading activity yet."}</p>
        </div>
        <div className="panel action-panel">
          <button type="button" className="primary-action" onClick={generateInsights}><Sparkles size={18} /> Insights</button>
          <button type="button" className="secondary-action" onClick={generateRecommendations}><Sparkles size={18} /> Recommend</button>
        </div>
      </section>
      <section className="split">
        <ListPanel title="Insights" items={insights} />
        <RecommendationPanel items={recommendations} />
      </section>
      <form className="panel form-grid" onSubmit={summarize}>
        <h2>Reader Summary</h2>
        <p className="muted">Build a fuller reading profile from your shelf, progress, pace, and taste signals.</p>
        <button className="primary-action" type="submit"><Bot size={18} /> Build My Reading Profile</button>
        {summary && <SummaryPanel summary={summary} />}
      </form>
    </div>
  );
}
