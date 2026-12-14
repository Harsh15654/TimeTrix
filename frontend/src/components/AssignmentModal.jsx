import { useState } from 'react';
import Button from './Button.jsx';
import Modal from './Modal.jsx';
import { getErrorMessage } from '../services/api.js';

// Checkbox list used for subject eligibility (faculty) and subject mapping (classes).
// The parent mounts this component only when it should be open.
export default function AssignmentModal({ title, description, options, initialSelectedIds, onSave, onClose }) {
  const [selected, setSelected] = useState(() => new Set(initialSelectedIds));
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const toggle = (id) => {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const save = async () => {
    setSaving(true);
    setError('');
    try {
      await onSave([...selected]);
      onClose();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      title={title}
      onClose={onClose}
      wide
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button onClick={save} disabled={saving}>
            {saving ? 'Saving...' : 'Save'}
          </Button>
        </>
      }
    >
      {description && <p className="mb-3 text-sm text-slate-500">{description}</p>}
      {error && <div className="mb-3 rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</div>}

      <div className="grid max-h-96 gap-2 overflow-y-auto sm:grid-cols-2">
        {options.map((option) => (
          <label
            key={option.id}
            className="flex cursor-pointer items-start gap-3 rounded-lg border border-slate-200 p-3 hover:bg-slate-50"
          >
            <input
              type="checkbox"
              className="mt-1 h-4 w-4"
              checked={selected.has(option.id)}
              onChange={() => toggle(option.id)}
            />
            <span>
              <span className="block text-sm font-medium text-slate-800">{option.label}</span>
              <span className="block text-xs text-slate-500">{option.sub}</span>
            </span>
          </label>
        ))}
      </div>
      <p className="mt-3 text-xs text-slate-500">{selected.size} selected</p>
    </Modal>
  );
}
