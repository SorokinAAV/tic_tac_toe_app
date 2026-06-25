/* app.js – Distributed Tic-Tac-Toe UI logic
 *
 * Flow:
 *  1. startSimulation() → POST /api/session/sessions         (create session)
 *  2.                   → EventSource /sse/games/{gameId}    (subscribe SSE)
 *  3.                   → POST /sessions/{id}/simulate       (kick off game)
 *  4. SSE "move"     events → renderBoard() + appendHistory()
 *  5. SSE "complete" events → showResult()
 *  6. newGame()      → resets UI state
 */

let sessionId  = null;
let gameId     = null;
let eventSource = null;
let moveCount   = 0;

const SYMBOLS = { X: '✕', O: '◯' };

// ── Entry point ──────────────────────────────────────────────────────────────

async function startSimulation() {
  setStatus('Creating session…', '');
  document.getElementById('startBtn').disabled = true;

  try {
    // 1. Create session
    const sessionRes = await apiFetch('/api/session/sessions', { method: 'POST' });
    sessionId = sessionRes.sessionId;
    gameId    = sessionRes.gameId;

    document.getElementById('infoSession').textContent = sessionId.substring(0, 8) + '…';
    document.getElementById('infoGame').textContent    = gameId.substring(0, 8) + '…';

    // 2. Subscribe to SSE
    openSse(gameId);

    // 3. Start simulation (server returns 202 immediately)
    await apiFetch(`/api/session/sessions/${sessionId}/simulate`, { method: 'POST' });
    setStatus('⚡ Simulation running…', '');

  } catch (err) {
    setStatus('❌ Error: ' + err.message, 'err');
    document.getElementById('startBtn').disabled = false;
  }
}

function newGame() {
  if (eventSource) { eventSource.close(); eventSource = null; }
  sessionId = gameId = null;
  moveCount = 0;
  clearBoard();
  clearHistory();
  document.getElementById('infoSession').textContent = '—';
  document.getElementById('infoGame').textContent    = '—';
  document.getElementById('infoMoves').textContent   = '0';
  document.getElementById('startBtn').disabled = false;
  document.getElementById('newBtn').disabled   = true;
  setStatus('Click Start Simulation to begin', '');
}

// ── SSE handling ─────────────────────────────────────────────────────────────

function openSse(gid) {
  if (eventSource) eventSource.close();
  eventSource = new EventSource(`/sse/games/${gid}`);

  eventSource.addEventListener('move', e => {
    const data = JSON.parse(e.data);
    renderBoard(data.board);
    appendHistory(data);
    document.getElementById('infoMoves').textContent = data.moveCount;
    setStatus(`⚡ Move ${data.moveCount}: Player ${data.player} → (${data.row},${data.col})`, '');
  });

  eventSource.addEventListener('complete', e => {
    const data = JSON.parse(e.data);
    renderBoard(data.board);
    showResult(data);
    eventSource.close();
    document.getElementById('newBtn').disabled = false;
  });

  eventSource.addEventListener('error', e => {
    try {
      const data = JSON.parse(e.data);
      setStatus('❌ ' + (data.errorMessage || 'Unknown error'), 'err');
    } catch (_) {
      // Connection error
    }
    document.getElementById('newBtn').disabled = false;
  });

  eventSource.onerror = () => {
    // Reconnect silently unless game is over
  };
}

// ── Board rendering ───────────────────────────────────────────────────────────

function renderBoard(board) {
  board.forEach((val, i) => {
    const cell = document.getElementById('c' + i);
    const prev = cell.textContent;
    if (val && !prev) {
      const cls = val.toLowerCase();
      cell.textContent = SYMBOLS[val] || val;
      cell.className   = 'cell ' + cls;
      // Trigger pop animation
      cell.classList.remove('pop');
      void cell.offsetWidth; // reflow
      cell.classList.add('pop');
    }
  });
}

function clearBoard() {
  for (let i = 0; i < 9; i++) {
    const cell = document.getElementById('c' + i);
    cell.textContent = '';
    cell.className   = 'cell';
    cell.removeAttribute('style');
  }
}

// ── History ───────────────────────────────────────────────────────────────────

function appendHistory(data) {
  const log   = document.getElementById('moveLog');
  const entry = document.createElement('div');
  entry.className = 'move-entry';
  entry.innerHTML = `
    <span class="badge ${data.player.toLowerCase()}">${SYMBOLS[data.player]}</span>
    <span class="pos">row ${data.row}, col ${data.col}</span>
    <span style="color:#475569;font-size:0.75rem;margin-left:auto">#${data.moveCount}</span>
  `;
  log.appendChild(entry);
  log.scrollTop = log.scrollHeight;
}

function clearHistory() {
  document.getElementById('moveLog').innerHTML = '';
}

// ── Result ────────────────────────────────────────────────────────────────────

function showResult(data) {
  if (data.winner === 'DRAW') {
    setStatus("🤝 It's a Draw!", 'draw');
  } else if (data.winner) {
    const sym = SYMBOLS[data.winner] || data.winner;
    setStatus(`🏆 Player ${data.winner} (${sym}) wins!`, 'win');
  } else {
    setStatus('Game over', '');
  }
  // Mark winning cells
  highlightWinner(data.board, data.winner);
}

function highlightWinner(board, winner) {
  if (!winner || winner === 'DRAW') return;
  const lines = [
    [0,1,2],[3,4,5],[6,7,8],
    [0,3,6],[1,4,7],[2,5,8],
    [0,4,8],[2,4,6]
  ];
  for (const line of lines) {
    if (line.every(i => board[i] === winner)) {
      line.forEach(i => {
        const cell = document.getElementById('c' + i);
        cell.classList.add(winner === 'X' ? 'win-x' : 'win-o');
      });
      break;
    }
  }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

async function apiFetch(url, options = {}) {
  const res = await fetch(url, {
    headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
    ...options
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({ detail: res.statusText }));
    throw new Error(err.detail || err.message || res.statusText);
  }
  return res.json();
}

function setStatus(text, cssClass) {
  const bar = document.getElementById('statusBar');
  bar.className = 'status-bar ' + (cssClass || '');
  document.getElementById('statusText').innerHTML = text;
}

