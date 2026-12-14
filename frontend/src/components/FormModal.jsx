import { useState } from 'react';
import Button from './Button.jsx';
import FormField, { inputClass } from './FormField.jsx';
import Modal from './Modal.jsx';
import { getErrorMessage, getFieldErrors } from '../services/api.js';

// Builds the initial form state from a field list and an existing record.
function buildInitial(fields, initialValues) {
  const state = {};
  fields.forEach((field) => {
    const fallback = field.type === 'checkbox' ? false : '';
    state[field.name] = initialValues[field.name] ?? field.default ?? fallback;
  });
  return state;
}

// Converts form strings into the types the backend expects.
// Empty optional values become null, numbers become Number, and checkboxes become boolean.
function normalize(fields, values) {
  const output = {};
  fields.forEach((field) => {
    let value = values[field.name];
    if (field.type === 'checkbox') {
      value = Boolean(value);
    } else if (field.type === 'number' || field.valueType === 'number') {
      value = value === '' || value === null || value === undefined ? null : Number(value);
    } else if (typeof value === 'string') {
      value = value.trim() === '' ? null : value.trim();
    }
    output[field.name] = value;
  });
  return output;
}

/**
 * Generic create/edit form.
 * It is mounted only while open, so its state starts fresh each time.
 * onSubmit receives normalized values and should throw on failure.
 */
export default function FormModal({ title, fields, initialValues = {}, onSubmit, onClose, wide = true }) {
  const [values, setValues] = useState(() => buildInitial(fields, initialValues));
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  const set = (name, value) => setValues((prev) => ({ ...prev, [name]: value }));

  const handleSubmit = async (event) => {
    event.preventDefault();

    const clientErrors = {};
    fields.forEach((field) => {
      if (field.hiddenWhen?.(values)) return;
      const value = values[field.name];
      if (field.required && (value === '' || value === null || value === undefined)) {
        clientErrors[field.name] = 'This field is required';
      }
    });
    if (Object.keys(clientErrors).length > 0) {
      setErrors(clientErrors);
      return;
    }

    setSaving(true);
    setErrors({});
    setFormError('');
    try {
      await onSubmit(normalize(fields, values));
      onClose();
    } catch (err) {
      setErrors(getFieldErrors(err));
      setFormError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const renderInput = (field) => {
    const common = {
      name: field.name,
      value: values[field.name],
      onChange: (event) => {
        const nextValue = event.target.value;
        setValues((prev) => ({
          ...prev,
          [field.name]: nextValue,
          ...(field.onValueChange?.(nextValue, prev) ?? {}),
        }));
      },
      disabled: field.disabledWhen?.(values) ?? false,
      className: inputClass,
      required: field.required,
      placeholder: field.placeholder,
      min: field.min,
      max: field.max,
      step: field.step,
    };

    if (field.type === 'select') {
      return (
        <select {...common}>
          <option value="">{field.placeholder ?? 'Select...'}</option>
          {(field.options ?? []).map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      );
    }
    return <input {...common} type={field.type ?? 'text'} />;
  };

  return (
    <Modal
      title={title}
      onClose={onClose}
      wide={wide}
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" form="form-modal" disabled={saving}>
            {saving ? 'Saving...' : 'Save'}
          </Button>
        </>
      }
    >
      <form id="form-modal" onSubmit={handleSubmit} className="grid gap-4 sm:grid-cols-2">
        {formError && <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700 sm:col-span-2">{formError}</div>}

        {fields.filter((field) => !field.hiddenWhen?.(values)).map((field) => (
          <div key={field.name} className={field.full || field.type === 'checkbox' ? 'sm:col-span-2' : ''}>
            {field.type === 'checkbox' ? (
              <label className="flex items-center gap-2 text-sm font-medium text-slate-700">
                <input
                  type="checkbox"
                  checked={Boolean(values[field.name])}
                  onChange={(event) => set(field.name, event.target.checked)}
                  disabled={field.disabledWhen?.(values) ?? false}
                  className="h-4 w-4 rounded border-slate-300"
                />
                {field.label}
              </label>
            ) : (
              <FormField label={field.label} required={field.required} error={errors[field.name]} hint={field.hint}>
                {renderInput(field)}
              </FormField>
            )}
          </div>
        ))}
      </form>
    </Modal>
  );
}
