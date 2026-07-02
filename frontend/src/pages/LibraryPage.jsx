import { Check, Pencil, X } from "lucide-react";
import { LibraryCard, Input } from "../components/CommonComponents.jsx";

export default function LibraryPage({ data, editingBook, setEditingBook, selectedBookId, setSelectedBookId, openReader, onStartEditBook, onSaveBookDetails, onCancelEditBook, onDeleteBook }) {
  return (
    <div className="stack">
      {editingBook && (
        <form className="panel form-grid" onSubmit={onSaveBookDetails}>
          <div className="section-head">
            <h2>Edit Book</h2>
            <button type="button" className="secondary-action" onClick={onCancelEditBook}>
              <X size={16} />
              Cancel
            </button>
          </div>
          <Input label="Title" value={editingBook.title} required onChange={(value) => setEditingBook({ ...editingBook, title: value })} />
          <Input label="Author" value={editingBook.author} onChange={(value) => setEditingBook({ ...editingBook, author: value })} />
          <Input label="Genre" value={editingBook.genre} onChange={(value) => setEditingBook({ ...editingBook, genre: value })} />
          <Input label="ISBN" value={editingBook.isbn} onChange={(value) => setEditingBook({ ...editingBook, isbn: value })} />
          <Input label="Pages" type="number" value={editingBook.pageCount} onChange={(value) => setEditingBook({ ...editingBook, pageCount: value })} />
          <Input label="Published Year" type="number" value={editingBook.publishedYear} onChange={(value) => setEditingBook({ ...editingBook, publishedYear: value })} />
          <Input label="Language" value={editingBook.language} onChange={(value) => setEditingBook({ ...editingBook, language: value })} />
          <label className="field">
            Description
            <textarea value={editingBook.description} onChange={(event) => setEditingBook({ ...editingBook, description: event.target.value })} rows={4} />
          </label>
          <button type="submit" className="primary-action">
            <Check size={16} />
            Save Details
          </button>
        </form>
      )}
      <section className="panel">
        <div className="section-head">
          <h2>My Shelf</h2>
          <span>{data.library.length} books</span>
        </div>
        <div className="item-grid">
          {data.library.map((item) => (
            <LibraryCard
              key={item.id}
              book={item.book}
              active={item.book.id === selectedBookId}
              onOpen={() => {
                setSelectedBookId(item.book.id);
                openReader(item.book.id);
              }}
              onEdit={() => onStartEditBook(item.book)}
              onDelete={() => onDeleteBook(item.book.id)}
            />
          ))}
        </div>
      </section>
    </div>
  );
}
