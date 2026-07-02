import { Upload } from "lucide-react";
import { Input } from "../components/CommonComponents.jsx";

export default function UploadPage({ uploadFile, setUploadFile, uploadDetails, setUploadDetails, uploadBook }) {
  return (
    <form className="panel form-grid upload-panel" onSubmit={uploadBook}>
      <h2>Upload PDF</h2>
      <label className="file-drop">
        <Upload size={28} />
        <input type="file" accept="application/pdf,.pdf" onChange={(event) => setUploadFile(event.target.files?.[0] || null)} />
      </label>
      <Input label="Title" value={uploadDetails.title} required onChange={(value) => setUploadDetails({ ...uploadDetails, title: value })} />
      <Input label="Author" value={uploadDetails.author} required onChange={(value) => setUploadDetails({ ...uploadDetails, author: value })} />
      <label className="field">
        Description (Optional)
        <textarea
          value={uploadDetails.description}
          onChange={(event) => setUploadDetails({ ...uploadDetails, description: event.target.value })}
          rows={4}
          maxLength={2000}
          placeholder="Add your own summary or notes for this PDF."
        />
      </label>
      <button className="primary-action" type="submit">
        <Upload size={18} />
        Upload
      </button>
    </form>
  );
}
