import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Link, Navigate, Route, Routes, useNavigate, useParams } from 'react-router-dom';
import api from './api/axiosInstance';
import { appointmentApi, authApi, patientApi, practitionerApi, prescriptionApi, medicalRecordApi, notificationApi } from './api/services';
import { AuthProvider, useAuth } from './auth/AuthContext';
import './index.css';

const errorMessage = (error, fallback) => error.response?.data?.message || error.response?.data?.error || fallback;
const stored = (key) => JSON.parse(localStorage.getItem(key) || 'null');
const save = (key, value) => localStorage.setItem(key, JSON.stringify(value));

function Layout({ children }) {
  const { user, role, logout } = useAuth();
  return <><header><Link className="brand" to="/"><span className="brand-mark">+</span><span>MediConnect</span></Link>
    <nav><Link to="/practitioners">Find a practitioner</Link>{user && <><Link to="/dashboard">Dashboard</Link><Link to="/appointments">Appointments</Link>{role !== 'PATIENT' && <Link to="/prescriptions">Prescriptions</Link>}<NotificationsBell user={user} /></>}
      {user ? <button className="link-button" onClick={logout}>Sign out</button> : <Link className="nav-signin" to="/login">Sign in</Link>}</nav>
  </header><main>{children}</main></>;
}

function NotificationsBell({ user }) {
  const [items, setItems] = useState([]), [open, setOpen] = useState(false), [error, setError] = useState('');
  const profile = stored('patientProfile');
  const userId = profile?.id || localStorage.getItem('practitionerId') || user?.userId;
  const load = async () => {
    if (!userId) return;
    try { setItems((await notificationApi.list(userId)).data); setError(''); }
    catch (e) { setError(errorMessage(e, 'Notifications are temporarily unavailable.')); }
  };
  useEffect(() => { load(); const timer = window.setInterval(load, 30000); return () => window.clearInterval(timer); }, [userId]);
  const markRead = async (item) => { if (!(item.isRead ?? item.read)) { await notificationApi.markRead(item.id); await load(); } };
  const markAll = async () => { if (userId) { await notificationApi.markAllRead(userId); await load(); } };
  const unread = items.filter((item) => !(item.isRead ?? item.read)).length;
  return <div className="notification-wrap"><button className="notification-bell" aria-label={`Notifications, ${unread} unread`} onClick={() => setOpen(!open)}>♧{unread > 0 && <span className="notification-count">{unread}</span>}</button>
    {open && <section className="notification-menu"><div className="notification-head"><strong>Notifications</strong><button className="notification-text-button" onClick={markAll}>Mark all read</button></div>{error && <p className="form-error">{error}</p>}{items.length === 0 ? <p className="notification-empty">You're all caught up.</p> : items.map((item) => <button className={`notification-item ${(item.isRead ?? item.read) ? '' : 'unread'}`} key={item.id} onClick={() => markRead(item)}><strong>{item.title}</strong><span>{item.message}</span><small>{item.notificationType || item.type} · {new Date(item.createdAt).toLocaleString()}</small></button>)}</section>}
  </div>;
}

function Protected({ children, roles }) {
  const { user, role } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(role)) return <Navigate to="/dashboard" replace />;
  return children;
}

function Home() {
  const { user } = useAuth();
  return <section className="hero"><span className="eyebrow">YOUR HEALTHCARE, CONNECTED</span><h1>Better care starts<br /><em>with a conversation.</em></h1><p>Find trusted practitioners, book consultations, and keep your care journey in one secure place.</p><div className="hero-actions"><Link className="button" to={user ? '/practitioners' : '/login'}>{user ? 'Find a practitioner' : 'Get started'}</Link><Link className="text-link" to="/practitioners">Explore providers →</Link></div><div className="feature-grid"><div><strong>01</strong><h3>Trusted providers</h3><p>Discover qualified practitioners across specialties.</p></div><div><strong>02</strong><h3>Simple booking</h3><p>Choose a time and consultation type that works for you.</p></div><div><strong>03</strong><h3>Connected care</h3><p>Keep appointments and prescriptions together.</p></div></div></section>;
}

function Login() {
  const { login } = useAuth(), navigate = useNavigate();
  const [form, setForm] = useState({ email: '', password: '' }), [error, setError] = useState(''), [loading, setLoading] = useState(false);
  const submit = async (event) => { event.preventDefault(); setError(''); setLoading(true); try { await login(form); navigate('/dashboard'); } catch (error) { setError(error.response?.status === 401 ? 'Incorrect username or password.' : errorMessage(error, 'Unable to sign in right now.')); } finally { setLoading(false); } };
  return <AuthShell eyebrow="WELCOME BACK" title={<>Care that fits<br /><em>your life.</em></>}><AuthCard title="Sign in" subtitle="Access your secure care portal."><form className="auth-form" onSubmit={submit}><Field label="Email"><input required type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="Enter your registered email" /></Field><Field label="Password"><input required type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} placeholder="Enter your password" /></Field><FormMessage message={error} /><button className="primary full" disabled={loading}>{loading ? 'Signing in…' : 'Sign in'}</button></form><p className="auth-footer">New to MediConnect? <Link to="/register">Create a patient account</Link></p></AuthCard></AuthShell>;
}

function Register() {
  const navigate = useNavigate(), [form, setForm] = useState({ username: '', email: '', password: '' }), [error, setError] = useState(''), [done, setDone] = useState(false);
  const submit = async (event) => { event.preventDefault(); setError(''); try { await authApi.register(form); setDone(true); setTimeout(() => navigate('/login'), 900); } catch (error) { setError(error.response?.status === 409 ? 'That username is already registered.' : errorMessage(error, 'Unable to create your account.')); } };
  return <AuthShell eyebrow="JOIN MEDICONNECT" title={<>Start your<br /><em>care journey.</em></>}><AuthCard title="Create patient account" subtitle="Your new account starts with the PATIENT role."><form className="auth-form" onSubmit={submit}><Field label="Username"><input required value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} placeholder="Choose a username" /></Field><Field label="Email"><input required type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="Enter your email" /></Field><Field label="Password"><input required minLength="6" type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} placeholder="At least 6 characters" /></Field><FormMessage message={error} success={done ? 'Account created. Redirecting to sign in…' : ''} /><button className="primary full">{done ? 'Account created' : 'Create account'}</button></form><p className="auth-footer">Already registered? <Link to="/login">Sign in</Link></p></AuthCard></AuthShell>;
}

function AuthShell({ eyebrow, title, children }) { return <section className="auth-page"><div className="auth-visual"><span className="eyebrow">{eyebrow}</span><h1>{title}</h1><p>Connect with trusted practitioners, manage consultations, and keep your care journey in one secure place.</p><div className="trust-row"><span>✓ Secure access</span><span>✓ Verified providers</span></div></div>{children}</section>; }
function AuthCard({ title, subtitle, children }) { return <div className="auth-card"><div className="auth-heading"><span className="mini-mark">+</span><div><h2>{title}</h2><p>{subtitle}</p></div></div>{children}<p className="privacy-note">Your information is protected with secure authentication.</p></div>; }
function Field({ label, children }) { return <label>{label}{children}</label>; }
function FormMessage({ message, success }) { return message ? <p className={success ? 'success' : 'form-error'} role="alert">{message}</p> : null; }

function Dashboard() {
  const { role, user } = useAuth();
  if (role === 'PRACTITIONER') return <PractitionerDashboard />;
  return <PatientDashboard user={user} />;
}

function PatientDashboard({ user }) {
  const [profile, setProfile] = useState(stored('patientProfile')), [appointments, setAppointments] = useState([]), [prescriptions, setPrescriptions] = useState([]), [records, setRecords] = useState([]), [error, setError] = useState('');
  useEffect(() => { if (!profile) return; Promise.allSettled([appointmentApi.patient(profile.id), prescriptionApi.patient(profile.id), medicalRecordApi.patient(profile.id)]).then((results) => { if (results[0].status === 'fulfilled') setAppointments(results[0].value.data); if (results[1].status === 'fulfilled') setPrescriptions(results[1].value.data); if (results[2].status === 'fulfilled') setRecords(results[2].value.data); if (results.some((r) => r.status === 'rejected')) setError('Some dashboard data could not be loaded.'); }); }, [profile]);
  return <DashboardLayout title={`Good to see you, ${user.sub}`} subtitle="Here is your care overview."><div className="stats"><Stat value={appointments.length} label="Appointments" /><Stat value={prescriptions.length} label="Prescriptions" /><Stat value={profile ? 'Ready' : 'Set up'} label="Patient profile" /></div><CareHighlights profile={profile} appointments={appointments} prescriptions={prescriptions} /><section className="dashboard-section"><div className="section-heading"><h2>Medical records</h2></div><MedicalRecordList items={records} /></section>{!profile ? <ProfileForm onCreated={setProfile} /> : <><ProfileSummary profile={profile} /><div className="section-heading"><h2>Upcoming appointments</h2><Link to="/appointments">View all</Link></div><DataList items={appointments.slice(0, 3)} empty="No appointments booked yet." render={(item) => <AppointmentCard item={item} />} /><div className="section-heading"><h2>Quick actions</h2></div><div className="action-grid"><Link to="/practitioners" className="action-card"><strong>Find a practitioner</strong><span>Browse specialties and book a consultation →</span></Link><Link to="/prescriptions" className="action-card"><strong>View prescriptions</strong><span>Access your digital treatment history →</span></Link></div></>}{error && <p className="form-error">{error}</p>}</DashboardLayout>;
}

function MedicalRecordList({ items }) {
  const [history, setHistory] = useState({}), [error, setError] = useState('');
  const toggle = async (id) => {
    if (history[id]) { setHistory({ ...history, [id]: null }); return; }
    try { setHistory({ ...history, [id]: (await medicalRecordApi.history(id)).data }); setError(''); }
    catch (e) { setError(errorMessage(e, 'Could not load record history.')); }
  };
  if (!items.length) return <p className="muted">Your practitioner’s medical records will appear here.</p>;
  return <div className="medical-record-list">{error && <p className="form-error">{error}</p>}{items.map((item) => <article className="data-card medical-record-card" key={item.id}><div><span className="badge">MEDICAL RECORD · {new Date(item.createdAt).toLocaleDateString()}</span><h3>{item.diagnosis}</h3><p><strong>Symptoms:</strong> {item.symptoms}</p><p><strong>Treatment plan:</strong> {item.treatmentPlan}</p>{item.medicalHistory && <p><strong>Medical history:</strong> {item.medicalHistory}</p>}{item.doctorNotes && <p><strong>Doctor notes:</strong> {item.doctorNotes}</p>}<button className="secondary-button" onClick={() => toggle(item.id)}>{history[item.id] ? 'Hide history' : 'View history'}</button>{Array.isArray(history[item.id]) && history[item.id].map((version) => <div className="record-version" key={version.id}><small>{new Date(version.changedAt).toLocaleString()} · {version.changedBy}</small><p><strong>{version.diagnosis}</strong> — {version.treatmentPlan}</p></div>)}</div><small>Appointment #{item.appointmentId}</small></article>)}</div>;
}

function CareHighlights({ profile, appointments, prescriptions }) {
  const nextAppointment = appointments[0];
  return <section className="care-highlights" aria-label="Care overview details">
    <div className="care-highlight-intro"><span className="badge">CARE OVERVIEW</span><h2>Your connected care journey</h2><p>Manage your profile, consultations, and treatment records from one secure dashboard.</p></div>
    <div className="care-highlight-list">
      <div className="care-highlight"><span className="highlight-icon">01</span><div><strong>Profile readiness</strong><p>{profile ? 'Your patient details are ready for appointment booking.' : 'Complete your profile to start booking consultations.'}</p></div></div>
      <div className="care-highlight"><span className="highlight-icon">02</span><div><strong>Next consultation</strong><p>{nextAppointment ? `${nextAppointment.appointmentDate || 'Scheduled'} · ${nextAppointment.startTime || 'Time to be confirmed'}` : 'No consultation scheduled yet. Find a practitioner to begin.'}</p></div></div>
      <div className="care-highlight"><span className="highlight-icon">03</span><div><strong>Digital records</strong><p>{prescriptions.length ? `${prescriptions.length} prescription record${prescriptions.length === 1 ? '' : 's'} available to review.` : 'Your digital prescriptions will appear here after a consultation.'}</p></div></div>
    </div>
  </section>;
}

function PractitionerDashboard() {
  const [id, setId] = useState(localStorage.getItem('practitionerId') || ''), [appointments, setAppointments] = useState([]), [records, setRecords] = useState([]), [editing, setEditing] = useState(null), [error, setError] = useState('');
  const load = async (event) => { event?.preventDefault(); if (!id) return; localStorage.setItem('practitionerId', id); const [a, r] = await Promise.allSettled([appointmentApi.practitioner(id), medicalRecordApi.practitioner(id)]); if (a.status === 'fulfilled') setAppointments(a.value.data); if (r.status === 'fulfilled') setRecords(r.value.data); setError(a.status === 'rejected' ? errorMessage(a.reason, 'Could not load practitioner appointments.') : r.status === 'rejected' ? errorMessage(r.reason, 'Medical records are temporarily unavailable.') : ''); };
  useEffect(() => { if (id) load(); }, []);
  return <DashboardLayout title="Practitioner workspace" subtitle="Manage your consultation schedule and patient care."><div className="notice">Enter your practitioner profile ID to load assigned appointments and medical records.</div><form className="inline-form" onSubmit={load}><input required type="number" placeholder="Practitioner profile ID" value={id} onChange={(e) => setId(e.target.value)} /><button className="primary">Load workspace</button></form>{error && <p className="form-error">{error}</p>}<div className="section-heading"><h2>Assigned appointments</h2></div><DataList items={appointments} empty="Load your profile to see assigned appointments." render={(item) => <PractitionerAppointmentCard item={item} onCreate={() => setEditing({ ...item, editing: false })} />} /><PractitionerMedicalRecords id={id} records={records} onEdit={(record) => setEditing({ ...record, editing: true })} onSaved={load} />{editing && <MedicalRecordEditor key={`${editing.editing ? editing.id : editing.id}-editor`} selected={editing} practitionerId={id} onClose={() => setEditing(null)} onSaved={async () => { setEditing(null); await load(); }} />}</DashboardLayout>;
}

function PractitionerAppointmentCard({ item, onCreate }) {
  return <article className="data-card"><div><span className="badge">{item.status}</span><h3>{item.appointmentDate} · {item.startTime}–{item.endTime}</h3><p>Patient #{item.patientId}</p></div><button onClick={onCreate}>Create medical record</button></article>;
}

function PractitionerMedicalRecords({ id, records, onEdit }) {
  if (!id) return null;
  return <section className="dashboard-section"><div className="section-heading"><h2>My medical records</h2></div><DataList items={records} empty="No medical records yet." render={(record) => <article className="data-card"><div><span className="badge">RECORD · APPOINTMENT #{record.appointmentId}</span><h3>{record.diagnosis}</h3><p>{record.symptoms}</p></div><button className="secondary-button" onClick={() => onEdit(record)}>Edit record</button></article>} /></section>;
}

function MedicalRecordEditor({ selected, practitionerId, onClose, onSaved }) {
  const [form, setForm] = useState({ patientId: selected.patientId, practitionerId: Number(practitionerId), appointmentId: selected.appointmentId, diagnosis: selected.diagnosis || '', symptoms: selected.symptoms || '', medicalHistory: selected.medicalHistory || '', treatmentPlan: selected.treatmentPlan || '', doctorNotes: selected.doctorNotes || '', prescriptionReference: selected.prescriptionReference || '' });
  const [error, setError] = useState(''), [busy, setBusy] = useState(false);
  const submit = async (event) => {
    event.preventDefault(); setBusy(true); setError('');
    const payload = { ...form, patientId: Number(form.patientId), practitionerId: Number(form.practitionerId), appointmentId: Number(form.appointmentId), prescriptionReference: form.prescriptionReference ? Number(form.prescriptionReference) : null };
    try { if (selected.editing) await medicalRecordApi.update(selected.id, payload); else await medicalRecordApi.create(payload); await onSaved(); }
    catch (e) { setError(errorMessage(e, 'Could not save this medical record.')); }
    finally { setBusy(false); }
  };
  const fields = [['diagnosis','Diagnosis'],['symptoms','Symptoms'],['medicalHistory','Medical history'],['treatmentPlan','Treatment plan'],['doctorNotes','Doctor notes'],['prescriptionReference','Prescription reference']];
  return <section className="record-editor"><div className="section-heading"><h2>{selected.editing ? 'Update medical record' : 'Create medical record'}</h2><button className="secondary-button" onClick={onClose}>Close</button></div><p>Patient #{selected.patientId} · Appointment #{selected.appointmentId}</p><form onSubmit={submit}>{fields.map(([key,label]) => <label key={key}>{label}{key === 'symptoms' || key === 'medicalHistory' || key === 'treatmentPlan' || key === 'doctorNotes' ? <textarea required={key === 'symptoms' || key === 'treatmentPlan'} value={form[key]} onChange={(e) => setForm({ ...form, [key]: e.target.value })} rows="3" /> : <input required={key === 'diagnosis'} type={key === 'prescriptionReference' ? 'number' : 'text'} value={form[key]} onChange={(e) => setForm({ ...form, [key]: e.target.value })} />}</label>)}<FormMessage message={error} /><button disabled={busy}>{busy ? 'Saving…' : 'Save medical record'}</button></form></section>;
}

function ProfileForm({ onCreated }) {
  const [form, setForm] = useState({ fullName: '', email: '', phone: '', dateOfBirth: '', gender: '', address: '', password: '' }), [error, setError] = useState('');
  const submit = async (event) => { event.preventDefault(); try { const result = await patientApi.create(form); save('patientProfile', result.data); onCreated(result.data); } catch (e) { setError(errorMessage(e, 'Could not create your patient profile.')); } };
  return <div className="profile-setup"><h2>Complete your patient profile</h2><p>We need these details before you can book an appointment.</p><form className="form-grid" onSubmit={submit}>{[['fullName','Full name'],['email','Email'],['phone','Phone'],['dateOfBirth','Date of birth'],['gender','Gender'],['address','Address']].map(([key, label]) => <Field key={key} label={label}><input required={['fullName','email','phone'].includes(key)} type={key === 'dateOfBirth' ? 'date' : 'text'} value={form[key]} onChange={(e) => setForm({ ...form, [key]: e.target.value })} /></Field>)}<FormMessage message={error} /><button className="primary">Save profile</button></form></div>;
}

function Directory() {
  const [providers, setProviders] = useState([]), [query, setQuery] = useState(''), [error, setError] = useState('');
  useEffect(() => { practitionerApi.list().then((r) => setProviders(r.data)).catch((e) => setError(errorMessage(e, 'Practitioner service is unavailable.'))); }, []);
  const filtered = providers.filter((p) => `${p.fullName} ${p.specialization}`.toLowerCase().includes(query.toLowerCase()));
  return <Page title="Find a practitioner" subtitle={`${filtered.length} provider${filtered.length === 1 ? '' : 's'} available in the directory.`}><div className="directory-intro"><div><strong>Personalised care, one secure place.</strong><p>Compare specialties, consultation fees, experience, and availability before booking.</p></div><span className="directory-lock">🔒 Secure booking</span></div><div className="directory-features"><div><b>01</b><strong>Browse specialists</strong><span>Find care by name or specialty.</span></div><div><b>02</b><strong>Review details</strong><span>See fees and availability.</span></div><div><b>03</b><strong>Book confidently</strong><span>Choose online or offline care.</span></div></div><input className="search" placeholder="Search by name or specialization" value={query} onChange={(e) => setQuery(e.target.value)} />{error && <p className="form-error">{error}</p>}<DataList items={filtered} empty="No practitioners match your search. Practitioner profiles will appear here when available." render={(p) => <article className="provider-card"><div className="avatar">{p.fullName?.charAt(0)}</div><div className="provider-info"><h3>{p.fullName}</h3><p>{p.specialization} · {p.qualification}</p><small>{p.experienceYears} years experience · {p.vendorName}</small><div className="provider-meta"><span>₹{p.consultationFee} consultation</span><span className={p.available ? 'available' : 'unavailable'}>{p.available ? '● Available' : '● Unavailable'}</span></div></div><Link className="button small" to={`/book/${p.id}`}>View profile</Link></article>} /></Page>;
}

function Book() {
  const { id } = useParams(), profile = stored('patientProfile'), [form, setForm] = useState({ patientId: profile?.id || '', practitionerId: id, appointmentDate: '', startTime: '', endTime: '', consultationType: 'ONLINE', reason: '', meetingLink: '' }), [message, setMessage] = useState('');
  const submit = async (event) => { event.preventDefault(); try { await appointmentApi.create({ ...form, patientId: Number(form.patientId), practitionerId: Number(form.practitionerId) }); setMessage('Appointment booked successfully.'); } catch (e) { setMessage(errorMessage(e, 'Booking failed. Check the selected time and profile.')); } };
  return <Page title="Book a consultation" subtitle="Choose a time and tell the practitioner how we can help."><form className="form-grid booking-form" onSubmit={submit}><Field label="Patient profile ID"><input required type="number" value={form.patientId} onChange={(e) => setForm({ ...form, patientId: e.target.value })} /></Field><Field label="Appointment date"><input required type="date" value={form.appointmentDate} onChange={(e) => setForm({ ...form, appointmentDate: e.target.value })} /></Field><Field label="Start time"><input required type="time" value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} /></Field><Field label="End time"><input required type="time" value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} /></Field><Field label="Consultation type"><select value={form.consultationType} onChange={(e) => setForm({ ...form, consultationType: e.target.value })}><option>ONLINE</option><option>OFFLINE</option></select></Field><Field label="Reason"><textarea maxLength="255" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} /></Field><FormMessage message={message} success={message.startsWith('Appointment')} /><button className="primary">Confirm booking</button></form></Page>;
}

function Appointments() { const profile = stored('patientProfile'), [items, setItems] = useState([]), [error, setError] = useState(''); useEffect(() => { if (!profile) return; appointmentApi.patient(profile.id).then((r) => setItems(r.data)).catch((e) => setError(errorMessage(e, 'Could not load appointments.'))); }, [profile]); return <Page title="My appointments" subtitle="Keep track of your upcoming and previous consultations.">{!profile ? <EmptyProfile /> : <DataList items={items} empty="No appointments found." render={(item) => <AppointmentCard item={item} />} />}{error && <p className="form-error">{error}</p>}</Page>; }
function Prescriptions() { const profile = stored('patientProfile'), [items, setItems] = useState([]), [error, setError] = useState(''); useEffect(() => { if (!profile) return; prescriptionApi.patient(profile.id).then((r) => setItems(Array.isArray(r.data) ? r.data : [r.data])).catch((e) => setError(errorMessage(e, 'Could not load prescriptions.'))); }, [profile]); return <Page title="Digital prescriptions" subtitle={`${items.length} prescription${items.length === 1 ? '' : 's'} in your treatment history.`}>{!profile ? <EmptyProfile /> : <DataList items={items} empty="No prescriptions found." render={(item) => <article className="data-card prescription-card"><div><span className="badge">PRESCRIPTION</span><h3>{item.diagnosis}</h3><p>{item.treatmentInstructions}</p>{item.items?.length > 0 && <div className="medications">{item.items.map((medication, index) => <div className="medication" key={`${medication.medicationName}-${index}`}><strong>{medication.medicationName}</strong><span>{medication.dosage} · {medication.frequency} · {medication.duration}</span>{medication.notes && <small>{medication.notes}</small>}</div>)}</div>}</div><small>Appointment #{item.appointmentId}</small></article>} />}{error && <p className="form-error">{error}</p>}</Page>; }
function AppointmentCard({ item, practitioner }) { return <article className="data-card"><div><span className="badge">{item.status}</span><h3>{item.appointmentDate} · {item.startTime}–{item.endTime}</h3><p>{item.consultationType} consultation · {practitioner ? `Patient #${item.patientId}` : `Practitioner #${item.practitionerId}`}</p></div>{item.meetingLink && <a href={item.meetingLink}>Join meeting</a>}</article>; }
function ProfileSummary({ profile }) { return <article className="profile-summary"><div className="profile-avatar">{profile.fullName?.charAt(0)}</div><div><span className="eyebrow">PATIENT PROFILE</span><h2>{profile.fullName}</h2><p>{profile.email} · {profile.phone}</p><small>{profile.gender || 'Profile'}{profile.dateOfBirth ? ` · Born ${profile.dateOfBirth}` : ''}{profile.address ? ` · ${profile.address}` : ''}</small></div><span className="profile-id">ID #{profile.id}</span></article>; }
function Stat({ value, label }) { return <div className="stat"><strong>{value}</strong><span>{label}</span></div>; }
function DashboardLayout({ title, subtitle, children }) { return <Page title={title} subtitle={subtitle}>{children}</Page>; }
function Page({ title, subtitle, children }) { return <section className="page"><div className="page-heading"><div><span className="eyebrow">MEDICONNECT</span><h1>{title}</h1><p>{subtitle}</p></div></div>{children}</section>; }
function DataList({ items, empty, render }) { return items.length ? <div className="data-list">{items.map((item, index) => <React.Fragment key={item.id || index}>{render(item)}</React.Fragment>)}</div> : <div className="empty-state"><span>◌</span><p>{empty}</p></div>; }
function EmptyProfile() { return <div className="empty-state"><p>Complete your patient profile from the dashboard to access this area.</p><Link className="button" to="/dashboard">Go to dashboard</Link></div>; }

function App() { return <BrowserRouter><AuthProvider><Layout><Routes><Route path="/" element={<Home />} /><Route path="/login" element={<Login />} /><Route path="/register" element={<Register />} /><Route path="/practitioners" element={<Directory />} /><Route path="/book/:id" element={<Protected roles={['PATIENT']}><Book /></Protected>} /><Route path="/dashboard" element={<Protected><Dashboard /></Protected>} /><Route path="/appointments" element={<Protected><Appointments /></Protected>} /><Route path="/prescriptions" element={<Protected><Prescriptions /></Protected>} /><Route path="*" element={<Navigate to="/" replace />} /></Routes></Layout></AuthProvider></BrowserRouter>; }

createRoot(document.getElementById('root')).render(<App />);
