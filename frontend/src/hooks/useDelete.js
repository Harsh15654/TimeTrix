import { getErrorMessage } from '../services/api.js';
import useNotification from './useNotification.js';

// Shared delete flow: confirm, call the API, notify, then refresh the list.
export default function useDelete() {
  const { notify } = useNotification();

  return async function remove({ message, action, onDone }) {
    if (!window.confirm(message)) return;
    try {
      await action();
      notify('Deleted successfully.');
      onDone?.();
    } catch (err) {
      notify(getErrorMessage(err), 'error');
    }
  };
}
