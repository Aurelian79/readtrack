import { Goal } from "lucide-react";
import { Input, ProgressBar, Fact } from "../components/CommonComponents.jsx";
import { formatNumber } from "../components/sessionHelpers.js";

export default function GoalsPage({ goal, setGoal, saveGoal, currentGoal, wrapped }) {
  return (
    <section className="split">
      <form className="panel form-grid" onSubmit={saveGoal}>
        <h2>Year Goal</h2>
        <Input label="Books" type="number" value={goal.targetBooks} onChange={(value) => setGoal({ ...goal, targetBooks: value })} />
        <Input label="Pages" type="number" value={goal.targetPages} onChange={(value) => setGoal({ ...goal, targetPages: value })} />
        <Input label="Minutes" type="number" value={goal.targetMinutes} onChange={(value) => setGoal({ ...goal, targetMinutes: value })} />
        <button className="primary-action" type="submit"><Goal size={18} /> Save</button>
      </form>
      <div className="panel">
        <h2>Progress</h2>
        <ProgressBar label="Books" value={currentGoal?.booksProgress ?? 0} />
        <ProgressBar label="Pages" value={currentGoal?.pagesProgress ?? 0} />
        <ProgressBar label="Minutes" value={currentGoal?.minutesProgress ?? 0} />
        <dl className="facts">
          <Fact label="Wrapped hours" value={formatNumber(wrapped?.totalHours)} />
          <Fact label="Longest streak" value={`${wrapped?.longestStreakDays ?? 0}d`} />
        </dl>
      </div>
    </section>
  );
}
