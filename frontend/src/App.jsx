import { useEffect, useState } from 'react';
import { api, clearSession, getSession, saveSession } from './api';

const EVENT_TYPES = ['CREATED', 'UPDATED', 'DELETED'];

export default function App() {
  const [session, setSession] = useState(() => getSession());
  const [authMode, setAuthMode] = useState('login');
  const [tab, setTab] = useState('endpoints');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [authForm, setAuthForm] = useState({ name: '', email: '', password: '' });

  const [apiKeys, setApiKeys] = useState([]);
  const [newRawKey, setNewRawKey] = useState('');
  const [keyToValidate, setKeyToValidate] = useState('');
  const [validateResult, setValidateResult] = useState('');

  const [endpoints, setEndpoints] = useState([]);
  const [endpointForm, setEndpointForm] = useState({
    url: '',
    active: true,
    eventTypes: ['CREATED']
  });

  const [events, setEvents] = useState([]);
  const [eventForm, setEventForm] = useState({
    eventType: 'CREATED',
    endpointId: '',
    payload: '{"message":"hello webhook"}'
  });
  const [selectedEventId, setSelectedEventId] = useState(null);
  const [attempts, setAttempts] = useState([]);

  useEffect(() => {
    if (session?.userId) {
      loadAll(session.userId);
    }
  }, [session?.userId]);

  async function loadAll(userId) {
    try {
      const [keys, eps, evs] = await Promise.all([
        api.getApiKeys(userId),
        api.getEndpoints(userId),
        api.getEvents(userId)
      ]);
      setApiKeys(keys);
      setEndpoints(eps);
      setEvents(evs);
    } catch (err) {
      setError(err.message);
    }
  }

  function clearMessages() {
    setError('');
    setNotice('');
  }

  async function handleAuth(e) {
    e.preventDefault();
    clearMessages();
    try {
      if (authMode === 'signup') {
        await api.signup(authForm);
        setNotice('Signup successful! Please log in.');
        setAuthMode('login');
      } else {
        const res = await api.login({ email: authForm.email, password: authForm.password });
        saveSession(res);
        setSession(res);
      }
    } catch (err) {
      setError(err.message);
    }
  }

  function handleLogout() {
    clearSession();
    setSession(null);
    setApiKeys([]);
    setEndpoints([]);
    setEvents([]);
    setAttempts([]);
    setNewRawKey('');
    clearMessages();
  }

  async function handleCreateApiKey() {
    clearMessages();
    try {
      const created = await api.createApiKey(session.userId);
      setNewRawKey(created.rawKey || '');
      setNotice('API key created. Copy it now—it will not be shown again.');
      setApiKeys(await api.getApiKeys(session.userId));
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleRotateKey(id) {
    clearMessages();
    try {
      const rotated = await api.rotateApiKey(id, session.userId);
      setNewRawKey(rotated.rawKey || '');
      setNotice('API key rotated.');
      setApiKeys(await api.getApiKeys(session.userId));
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleRevokeKey(id) {
    clearMessages();
    try {
      await api.revokeApiKey(id, session.userId);
      setNotice('API key revoked.');
      setApiKeys(await api.getApiKeys(session.userId));
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleDeleteKey(id) {
    clearMessages();
    try {
      await api.deleteApiKey(id, session.userId);
      setNotice('API key deleted.');
      setApiKeys(await api.getApiKeys(session.userId));
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleValidateKey(e) {
    e.preventDefault();
    clearMessages();
    setValidateResult('');
    try {
      const res = await api.validateApiKey(keyToValidate);
      setValidateResult(`Valid key for userId ${res.userId}`);
    } catch (err) {
      setValidateResult(`Invalid: ${err.message}`);
    }
  }

  function toggleEventType(type) {
    setEndpointForm((prev) => {
      const exists = prev.eventTypes.includes(type);
      return {
        ...prev,
        eventTypes: exists ? prev.eventTypes.filter((t) => t !== type) : [...prev.eventTypes, type]
      };
    });
  }

  async function handleCreateEndpoint(e) {
    e.preventDefault();
    clearMessages();
    try {
      await api.createEndpoint(session.userId, endpointForm);
      setEndpointForm({ url: '', active: true, eventTypes: ['CREATED'] });
      setNotice('Endpoint created.');
      setEndpoints(await api.getEndpoints(session.userId));
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleToggleEndpoint(ep) {
    clearMessages();
    try {
      await api.updateEndpoint(ep.id, session.userId, { active: !ep.active });
      setEndpoints(await api.getEndpoints(session.userId));
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleDeleteEndpoint(id) {
    clearMessages();
    try {
      await api.deleteEndpoint(id, session.userId);
      setNotice('Endpoint deleted.');
      setEndpoints(await api.getEndpoints(session.userId));
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleCreateEvent(e, enqueueNow) {
    e.preventDefault();
    clearMessages();
    try {
      const body = {
        userId: session.userId,
        eventType: eventForm.eventType,
        endpointId: eventForm.endpointId ? Number(eventForm.endpointId) : null,
        payload: eventForm.payload
      };
      const created = await api.createEvent(body, enqueueNow);
      setNotice(enqueueNow ? `Event #${created.id} created & delivered.` : `Event #${created.id} created.`);
      setEvents(await api.getEvents(session.userId));
      if (enqueueNow) {
        await loadAttempts(created.id);
      }
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleEnqueueEvent(eventId) {
    clearMessages();
    try {
      await api.enqueueEvent(eventId);
      setNotice(`Event #${eventId} delivered.`);
      await loadAttempts(eventId);
    } catch (err) {
      setError(err.message);
    }
  }

  async function loadAttempts(eventId) {
    try {
      setSelectedEventId(eventId);
      setAttempts(await api.getDeliveryAttempts(eventId));
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleReplay(attemptId) {
    clearMessages();
    try {
      await api.replayDelivery(attemptId);
      setNotice(`Replayed attempt #${attemptId}.`);
      if (selectedEventId) {
        await loadAttempts(selectedEventId);
      }
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleRetryDue() {
    clearMessages();
    try {
      await api.retryFailed();
      setNotice('Triggered retry check for due deliveries.');
      if (selectedEventId) {
        await loadAttempts(selectedEventId);
      }
    } catch (err) {
      setError(err.message);
    }
  }

  if (!session) {
    return (
      <div className="auth-box">
        <h2>{authMode === 'login' ? 'Log In' : 'Sign Up'}</h2>
        {error && <div className="alert error">{error}</div>}
        {notice && <div className="alert success">{notice}</div>}
        <form className="form-col" onSubmit={handleAuth}>
          {authMode === 'signup' && (
            <input
              type="text"
              placeholder="Name"
              value={authForm.name}
              onChange={(e) => setAuthForm({ ...authForm, name: e.target.value })}
              required
            />
          )}
          <input
            type="email"
            placeholder="Email"
            value={authForm.email}
            onChange={(e) => setAuthForm({ ...authForm, email: e.target.value })}
            required
          />
          <input
            type="password"
            placeholder="Password (min 8 chars)"
            value={authForm.password}
            onChange={(e) => setAuthForm({ ...authForm, password: e.target.value })}
            required
          />
          <button type="submit">{authMode === 'login' ? 'Log In' : 'Create Account'}</button>
        </form>
        <p className="muted" style={{ marginTop: 14 }}>
          {authMode === 'login' ? 'Need an account? ' : 'Already have an account? '}
          <button
            type="button"
            className="secondary"
            onClick={() => {
              clearMessages();
              setAuthMode(authMode === 'login' ? 'signup' : 'login');
            }}
          >
            {authMode === 'login' ? 'Sign Up' : 'Log In'}
          </button>
        </p>
      </div>
    );
  }

  return (
    <div className="container">
      <div className="header">
        <div>
          <h2 style={{ margin: 0 }}>Webhook Delivery</h2>
          <span className="muted">
            Signed in as {session.name} ({session.email}) — userId: {session.userId}
          </span>
        </div>
        <button className="secondary" onClick={handleLogout}>
          Log Out
        </button>
      </div>

      {error && <div className="alert error">{error}</div>}
      {notice && <div className="alert success">{notice}</div>}

      <div className="tabs">
        <button className={`tab ${tab === 'endpoints' ? 'active' : ''}`} onClick={() => setTab('endpoints')}>
          Endpoints ({endpoints.length})
        </button>
        <button className={`tab ${tab === 'apikeys' ? 'active' : ''}`} onClick={() => setTab('apikeys')}>
          API Keys ({apiKeys.length})
        </button>
        <button className={`tab ${tab === 'events' ? 'active' : ''}`} onClick={() => setTab('events')}>
          Events &amp; Deliveries ({events.length})
        </button>
      </div>

      {tab === 'endpoints' && (
        <>
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Create Endpoint</h3>
            <form className="form-col" onSubmit={handleCreateEndpoint}>
              <input
                type="url"
                placeholder="https://example.com/webhook"
                value={endpointForm.url}
                onChange={(e) => setEndpointForm({ ...endpointForm, url: e.target.value })}
                required
              />
              <div className="row">
                <span className="muted">Subscribe to:</span>
                {EVENT_TYPES.map((type) => (
                  <label key={type} className="row" style={{ gap: 4 }}>
                    <input
                      type="checkbox"
                      checked={endpointForm.eventTypes.includes(type)}
                      onChange={() => toggleEventType(type)}
                    />
                    {type}
                  </label>
                ))}
              </div>
              <div>
                <button type="submit">Add Endpoint</button>
              </div>
            </form>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Your Endpoints</h3>
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>URL</th>
                  <th>Events</th>
                  <th>Secret</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {endpoints.map((ep) => (
                  <tr key={ep.id}>
                    <td>{ep.id}</td>
                    <td>{ep.url}</td>
                    <td>{(ep.eventTypes || []).join(', ') || 'None'}</td>
                    <td>
                      <code>{ep.secret || '-'}</code>
                    </td>
                    <td>
                      <span className={`badge ${ep.active ? 'ok' : 'fail'}`}>
                        {ep.active ? 'Active' : 'Disabled'}
                      </span>
                    </td>
                    <td className="row">
                      <button className="secondary" onClick={() => handleToggleEndpoint(ep)}>
                        {ep.active ? 'Disable' : 'Enable'}
                      </button>
                      <button className="danger" onClick={() => handleDeleteEndpoint(ep.id)}>
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
                {endpoints.length === 0 && (
                  <tr>
                    <td colSpan="6" className="muted">
                      No endpoints yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </>
      )}

      {tab === 'apikeys' && (
        <>
          <div className="card">
            <div className="row" style={{ justifyContent: 'space-between' }}>
              <h3 style={{ margin: 0 }}>API Keys</h3>
              <button onClick={handleCreateApiKey}>Create API Key</button>
            </div>
            {newRawKey && (
              <div className="alert success" style={{ marginTop: 12 }}>
                Raw Key: <code>{newRawKey}</code>
              </div>
            )}
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Prefix</th>
                  <th>Status</th>
                  <th>Created</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {apiKeys.map((k) => (
                  <tr key={k.id}>
                    <td>{k.id}</td>
                    <td>
                      <code>{k.keyPrefix}</code>
                    </td>
                    <td>
                      <span className={`badge ${k.revoked ? 'fail' : 'ok'}`}>
                        {k.revoked ? 'Revoked' : 'Active'}
                      </span>
                    </td>
                    <td className="muted">{k.createdAt}</td>
                    <td className="row">
                      <button className="secondary" onClick={() => handleRotateKey(k.id)}>
                        Rotate
                      </button>
                      {!k.revoked && (
                        <button className="warning" onClick={() => handleRevokeKey(k.id)}>
                          Revoke
                        </button>
                      )}
                      <button className="danger" onClick={() => handleDeleteKey(k.id)}>
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
                {apiKeys.length === 0 && (
                  <tr>
                    <td colSpan="5" className="muted">
                      No API keys yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Validate API Key</h3>
            <form className="row" onSubmit={handleValidateKey}>
              <input
                type="text"
                placeholder="Paste whk_... key"
                value={keyToValidate}
                onChange={(e) => setKeyToValidate(e.target.value)}
                style={{ flex: 1 }}
                required
              />
              <button type="submit">Validate</button>
            </form>
            {validateResult && (
              <p className="muted" style={{ marginTop: 10 }}>
                {validateResult}
              </p>
            )}
          </div>
        </>
      )}

      {tab === 'events' && (
        <>
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Trigger Event</h3>
            <form className="form-col" onSubmit={(e) => handleCreateEvent(e, true)}>
              <div className="row">
                <select
                  value={eventForm.eventType}
                  onChange={(e) => setEventForm({ ...eventForm, eventType: e.target.value })}
                >
                  {EVENT_TYPES.map((t) => (
                    <option key={t} value={t}>
                      {t}
                    </option>
                  ))}
                </select>
                <select
                  value={eventForm.endpointId}
                  onChange={(e) => setEventForm({ ...eventForm, endpointId: e.target.value })}
                >
                  <option value="">All matching endpoints</option>
                  {endpoints.map((ep) => (
                    <option key={ep.id} value={ep.id}>
                      #{ep.id} - {ep.url}
                    </option>
                  ))}
                </select>
              </div>
              <textarea
                rows="3"
                placeholder='{"key":"value"}'
                value={eventForm.payload}
                onChange={(e) => setEventForm({ ...eventForm, payload: e.target.value })}
              />
              <div className="row">
                <button type="submit">Create &amp; Deliver</button>
                <button type="button" className="secondary" onClick={(e) => handleCreateEvent(e, false)}>
                  Create Only
                </button>
                <button type="button" className="secondary" onClick={handleRetryDue}>
                  Retry Failed Due
                </button>
              </div>
            </form>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Events</h3>
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Type</th>
                  <th>Endpoint</th>
                  <th>Payload</th>
                  <th>Timestamp</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {events.map((ev) => (
                  <tr key={ev.id}>
                    <td>{ev.id}</td>
                    <td>{ev.eventType}</td>
                    <td>{ev.endpointId || 'Matched'}</td>
                    <td>
                      <code>{ev.payload || '-'}</code>
                    </td>
                    <td className="muted">{ev.timestamp}</td>
                    <td className="row">
                      <button onClick={() => handleEnqueueEvent(ev.id)}>Deliver</button>
                      <button className="secondary" onClick={() => loadAttempts(ev.id)}>
                        Attempts
                      </button>
                    </td>
                  </tr>
                ))}
                {events.length === 0 && (
                  <tr>
                    <td colSpan="6" className="muted">
                      No events yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          {selectedEventId && (
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Delivery Attempts for Event #{selectedEventId}</h3>
              <table className="table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Attempt #</th>
                    <th>Endpoint</th>
                    <th>Status</th>
                    <th>HTTP</th>
                    <th>Response / Error</th>
                    <th>Next Retry</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {attempts.map((a) => (
                    <tr key={a.id}>
                      <td>{a.id}</td>
                      <td>{a.attemptNumber}</td>
                      <td>{a.endpointUrl}</td>
                      <td>
                        <span
                          className={`badge ${
                            a.status === 'SUCCESS' ? 'ok' : a.status === 'FAILED' ? 'fail' : 'pending'
                          }`}
                        >
                          {a.status}
                        </span>
                      </td>
                      <td>{a.responseStatus ?? '-'}</td>
                      <td>
                        <code>{a.responseBody || '-'}</code>
                      </td>
                      <td className="muted">{a.nextRetryAt || '-'}</td>
                      <td>
                        <button className="secondary" onClick={() => handleReplay(a.id)}>
                          Replay
                        </button>
                      </td>
                    </tr>
                  ))}
                  {attempts.length === 0 && (
                    <tr>
                      <td colSpan="8" className="muted">
                        No delivery attempts yet.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </div>
  );
}
