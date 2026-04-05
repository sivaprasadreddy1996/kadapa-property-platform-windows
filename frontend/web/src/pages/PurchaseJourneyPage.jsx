import React, { useEffect, useMemo, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import { propertyApi, purchaseJourneyApi } from '../api';

const STAGES = ['DECISION', 'AGREEMENT', 'LEGAL_REVIEW', 'PAYMENT_PLAN', 'REGISTRATION', 'COMPLETED'];

const formatLabel = (value) => (value || '')
  .toString()
  .toLowerCase()
  .split('_')
  .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
  .join(' ');

const formatPrice = (amount) => {
  const value = Number(amount);
  if (!value) return 'Rs. 0';
  if (value >= 10000000) return `Rs. ${(value / 10000000).toFixed(2)} Cr`;
  if (value >= 100000) return `Rs. ${(value / 100000).toFixed(2)} L`;
  return `Rs. ${value.toLocaleString('en-IN')}`;
};

const formatDate = (value) => value
  ? new Date(value).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })
  : 'Not set';

const formatDateTime = (value) => value
  ? new Date(value).toLocaleString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', hour: 'numeric', minute: '2-digit' })
  : 'Not updated yet';

const daysUntil = (value) => {
  if (!value) return null;
  const now = new Date();
  now.setHours(0, 0, 0, 0);
  const target = new Date(value);
  target.setHours(0, 0, 0, 0);
  return Math.round((target.getTime() - now.getTime()) / 86400000);
};

export default function PurchaseJourneyPage() {
  const { id } = useParams();
  const [searchParams] = useSearchParams();
  const journeyId = searchParams.get('journeyId');
  const queryClient = useQueryClient();
  const [startForm, setStartForm] = useState({ agreedPrice: '', agreementTargetDate: '', registrationTargetDate: '', nextAction: '', notificationsEnabled: true });
  const [editForm, setEditForm] = useState({ agreedPrice: '', agreementTargetDate: '', registrationTargetDate: '', nextAction: '', notificationsEnabled: true });

  const { data: property, isLoading: propertyLoading } = useQuery({
    queryKey: ['property', id],
    queryFn: () => propertyApi.getById(id).then((response) => response.data),
  });

  const { data: featureFlags, isLoading: featureLoading } = useQuery({
    queryKey: ['propertyFeatureFlags'],
    queryFn: () => propertyApi.getFeatureFlags().then((response) => response.data),
  });

  const { data: journey, isLoading: journeyLoading } = useQuery({
    queryKey: ['purchaseJourney', id, journeyId],
    enabled: Boolean(featureFlags?.purchaseJourneyEnabled && id),
    retry: false,
    queryFn: async () => {
      try {
        const response = journeyId ? await purchaseJourneyApi.getById(journeyId) : await purchaseJourneyApi.getByProperty(id);
        return response.data;
      } catch (error) {
        if (error.response?.status === 404) return null;
        throw error;
      }
    },
  });

  useEffect(() => {
    if (!property) return;
    setStartForm((current) => ({
      ...current,
      agreedPrice: current.agreedPrice || Math.round(Number(property.price || 0)).toString(),
      agreementTargetDate: current.agreementTargetDate || new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10),
      registrationTargetDate: current.registrationTargetDate || new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 10),
      nextAction: current.nextAction || 'Confirm agreement terms, verify title documents and plan the first 25% milestone payment.',
    }));
  }, [property]);

  useEffect(() => {
    if (!journey) return;
    setEditForm({
      agreedPrice: Math.round(Number(journey.agreedPrice || 0)).toString(),
      agreementTargetDate: journey.agreementTargetDate || '',
      registrationTargetDate: journey.registrationTargetDate || '',
      nextAction: journey.nextAction || '',
      notificationsEnabled: Boolean(journey.notificationsEnabled),
    });
  }, [journey]);

  const invalidateJourney = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['purchaseJourney'] }),
      queryClient.invalidateQueries({ queryKey: ['purchaseJourneysMine'] }),
      queryClient.invalidateQueries({ queryKey: ['property', id] }),
    ]);
  };

  const startJourneyMutation = useMutation({
    mutationFn: () => purchaseJourneyApi.start(id, {
      agreedPrice: Number(startForm.agreedPrice),
      agreementTargetDate: startForm.agreementTargetDate,
      registrationTargetDate: startForm.registrationTargetDate,
      nextAction: startForm.nextAction,
      notificationsEnabled: startForm.notificationsEnabled,
    }),
    onSuccess: async () => { toast.success('Purchase journey started.'); await invalidateJourney(); },
    onError: () => toast.error('Unable to start the purchase journey right now.'),
  });

  const updateJourneyMutation = useMutation({
    mutationFn: (payload) => purchaseJourneyApi.update(journey.id, payload),
    onSuccess: async () => { toast.success('Journey updated.'); await invalidateJourney(); },
    onError: (error) => toast.error(error.response?.data?.message || 'Unable to update the journey.'),
  });

  const checklistMutation = useMutation({
    mutationFn: ({ type, key, status }) => type === 'document'
      ? purchaseJourneyApi.updateDocument(journey.id, key, { status })
      : purchaseJourneyApi.updateLegalTask(journey.id, key, { status }),
    onSuccess: async () => { toast.success('Checklist updated.'); await invalidateJourney(); },
    onError: () => toast.error('Unable to update the checklist item.'),
  });

  const milestoneMutation = useMutation({
    mutationFn: ({ key, status }) => purchaseJourneyApi.updateMilestone(journey.id, key, { status }),
    onSuccess: async () => { toast.success('Milestone updated.'); await invalidateJourney(); },
    onError: (error) => toast.error(error.response?.data?.message || 'Unable to update the milestone.'),
  });

  const reminderMutation = useMutation({
    mutationFn: (key) => purchaseJourneyApi.sendMilestoneReminder(journey.id, key),
    onSuccess: async () => { toast.success('Reminder sent.'); await invalidateJourney(); },
    onError: (error) => toast.error(error.response?.data?.message || 'Unable to send reminder right now.'),
  });

  const completeMutation = useMutation({
    mutationFn: () => purchaseJourneyApi.complete(journey.id),
    onSuccess: async () => { toast.success('Registration workflow marked complete.'); await invalidateJourney(); },
    onError: (error) => toast.error(error.response?.data?.message || 'Unable to complete the workflow right now.'),
  });

  const progress = useMemo(() => {
    if (!journey) return 0;
    return Math.max(16, Math.round(((STAGES.indexOf(journey.stage) + 1) / STAGES.length) * 100));
  }, [journey]);
  const docsReady = journey?.documents?.filter((item) => item.status === 'READY').length || 0;
  const legalReady = journey?.legalTasks?.filter((item) => item.status === 'READY').length || 0;
  const paidMilestones = journey?.milestones?.filter((item) => item.status === 'PAID').length || 0;
  const readyCount = (journey?.documents?.length || 0) + (journey?.legalTasks?.length || 0) + (journey?.milestones?.length || 0);
  const readiness = readyCount ? Math.round(((docsReady + legalReady + paidMilestones) / readyCount) * 100) : 0;
  const nextMilestone = journey?.milestones?.find((item) => item.status !== 'PAID');
  const nextStage = journey ? STAGES[Math.min(STAGES.indexOf(journey.stage) + 1, STAGES.length - 1)] : null;
  const locked = journey?.status === 'COMPLETED' || journey?.stage === 'COMPLETED';
  const allDocumentsReady = journey?.documents?.every((item) => !item.required || item.status === 'READY');
  const allLegalReady = journey?.legalTasks?.every((item) => !item.required || item.status === 'READY');
  const allMilestonesPaid = journey?.milestones?.every((item) => item.status === 'PAID');
  const canComplete = Boolean(journey && allDocumentsReady && allLegalReady && allMilestonesPaid && !locked);
  const daysToRegistration = daysUntil(journey?.registrationTargetDate);

  if (propertyLoading || featureLoading || journeyLoading) return <div className="loading-page"><div className="spinner" /></div>;
  if (!property) return <div className="error-page">Property not found</div>;

  if (!featureFlags?.purchaseJourneyEnabled || (journeyId && !journey)) {
    return (
      <div className="purchase-journey-page">
        <section className="purchase-disabled section">
          <span className="section-kicker">{featureFlags?.purchaseJourneyEnabled ? 'Journey missing' : 'Feature flag off'}</span>
          <h1>{featureFlags?.purchaseJourneyEnabled ? 'That deal workspace could not be found.' : 'End-to-end closure workflow is currently disabled.'}</h1>
          <p>{featureFlags?.purchaseJourneyEnabled ? 'Open the buyer’s purchase journey from the dashboard again or return to the property detail page.' : 'Enable the purchase journey feature flag in the backend to turn on agreement, legal, milestone and registration steps.'}</p>
          <Link to={`/property/${id}`} className="btn-secondary">Back to property</Link>
        </section>
      </div>
    );
  }

  return (
    <div className="purchase-journey-page">
      <section className="section purchase-hero">
        <div className="purchase-hero-copy">
          <span className="section-kicker">End-to-end closure</span>
          <h1>{journey ? 'Move the deal with one shared workspace.' : 'Turn buyer intent into a guided registration workflow.'}</h1>
          <p>Keep agreement steps, legal checks, 25% milestone payments and registration planning in one place for <strong>{property.title}</strong>.</p>
          {journey && <div className="purchase-pill-list"><span className="purchase-pill">Readiness {readiness}%</span><span className="purchase-pill">Next {nextMilestone ? nextMilestone.label : 'Registration closeout'}</span></div>}
          <div className="purchase-hero-actions">
            <Link to={`/property/${id}`} className="btn-secondary">Back to property</Link>
            {journey && (
              <button type="button" className="btn-primary" onClick={() => updateJourneyMutation.mutate({ stage: nextStage })} disabled={locked || !nextStage || nextStage === journey.stage || updateJourneyMutation.isPending}>
                {locked ? 'Journey completed' : updateJourneyMutation.isPending ? 'Updating...' : `Move To ${formatLabel(nextStage)}`}
              </button>
            )}
          </div>
        </div>

        <div className="purchase-summary-card">
          {journey ? (
            <>
              <div className="purchase-progress-ring"><strong>{progress}%</strong><span>workflow complete</span></div>
              <div className="purchase-progress-track"><span className="purchase-progress-fill" style={{ width: `${progress}%` }} /></div>
              <div className="purchase-summary-meta">
                <div><label>Current stage</label><strong>{formatLabel(journey.stage)}</strong></div>
                <div><label>Agreed price</label><strong>{formatPrice(journey.agreedPrice)}</strong></div>
                <div><label>Total paid</label><strong>{formatPrice(journey.totalPaid)}</strong></div>
                <div><label>Registration target</label><strong>{formatDate(journey.registrationTargetDate)}</strong></div>
              </div>
            </>
          ) : (
            <>
              <div className="purchase-summary-intro"><strong>New workflow</strong><span>Start with dates, milestone planning and reminder preferences.</span></div>
              <div className="purchase-summary-meta">
                <div><label>Listing price</label><strong>{formatPrice(property.price)}</strong></div>
                <div><label>Milestone split</label><strong>25% x 4</strong></div>
                <div><label>Includes</label><strong>Agreement, legal, registration</strong></div>
              </div>
            </>
          )}
        </div>
      </section>

      {!journey ? (
        <section className="section purchase-start-card">
          <div className="section-heading"><div><span className="section-kicker">Start workflow</span><h2 className="section-title">Create the buyer journey and unlock the next steps</h2></div></div>
          <div className="purchase-start-grid">
            <label className="hero-field"><span>Agreed price</span><input type="number" value={startForm.agreedPrice} onChange={(event) => setStartForm((current) => ({ ...current, agreedPrice: event.target.value }))} /></label>
            <label className="hero-field"><span>Agreement target</span><input type="date" value={startForm.agreementTargetDate} onChange={(event) => setStartForm((current) => ({ ...current, agreementTargetDate: event.target.value }))} /></label>
            <label className="hero-field"><span>Registration target</span><input type="date" value={startForm.registrationTargetDate} onChange={(event) => setStartForm((current) => ({ ...current, registrationTargetDate: event.target.value }))} /></label>
            <label className="hero-field purchase-start-wide"><span>Next action</span><textarea value={startForm.nextAction} onChange={(event) => setStartForm((current) => ({ ...current, nextAction: event.target.value }))} /></label>
          </div>
          <label className="purchase-toggle"><input type="checkbox" checked={startForm.notificationsEnabled} onChange={(event) => setStartForm((current) => ({ ...current, notificationsEnabled: event.target.checked }))} /><span>Enable payment and milestone reminders</span></label>
          <div className="purchase-start-actions"><button type="button" className="btn-primary" onClick={() => startJourneyMutation.mutate()} disabled={startJourneyMutation.isPending}>{startJourneyMutation.isPending ? 'Starting...' : 'Start purchase journey'}</button></div>
        </section>
      ) : (
        <>
          <section className="section purchase-overview-grid">
            <article className="purchase-overview-card"><span className="section-kicker">Participants</span><h3>Buyer and advisor</h3><div className="purchase-overview-list"><div className="purchase-contact-card"><label>Buyer</label><strong>{journey.buyerName || 'Buyer'}</strong><span>{journey.buyerMobile || 'Mobile pending'}</span></div><div className="purchase-contact-card"><label>Advisor</label><strong>{journey.agentName || 'Property Advisor'}</strong><span>{journey.agentMobile || 'Mobile pending'}</span></div></div></article>
            <article className="purchase-overview-card"><span className="section-kicker">Readiness</span><h3>Closure scorecard</h3><div className="purchase-kpi-list"><div className="purchase-kpi"><strong>{docsReady}/{journey.documents.length}</strong><span>Documents ready</span></div><div className="purchase-kpi"><strong>{legalReady}/{journey.legalTasks.length}</strong><span>Legal ready</span></div><div className="purchase-kpi"><strong>{paidMilestones}/{journey.milestones.length}</strong><span>Milestones paid</span></div></div></article>
            <article className="purchase-overview-card"><span className="section-kicker">Timeline</span><h3>Key dates</h3><div className="purchase-overview-list"><div className="purchase-meta-row"><label>Agreement target</label><strong>{formatDate(journey.agreementTargetDate)}</strong></div><div className="purchase-meta-row"><label>Registration target</label><strong>{formatDate(journey.registrationTargetDate)}</strong></div><div className="purchase-meta-row"><label>Days to registration</label><strong>{daysToRegistration === null ? 'Not scheduled' : `${daysToRegistration} days`}</strong></div></div></article>
            <article className="purchase-overview-card"><span className="section-kicker">Next payment</span><h3>Upcoming milestone</h3><div className="purchase-overview-list"><div className="purchase-meta-row"><label>Step</label><strong>{nextMilestone ? nextMilestone.label : 'All milestones complete'}</strong></div><div className="purchase-meta-row"><label>Amount</label><strong>{nextMilestone ? formatPrice(nextMilestone.amount) : 'Rs. 0'}</strong></div><div className="purchase-meta-row"><label>Reminder mode</label><strong>{journey.notificationsEnabled ? 'Notifications enabled' : 'Notifications paused'}</strong></div></div></article>
          </section>

          <section className="section purchase-panel purchase-action-card">
            <div className="section-heading"><div><span className="section-kicker">Action center</span><h2 className="section-title">Keep dates, next action and reminders aligned</h2></div><button type="button" className="btn-primary" onClick={() => updateJourneyMutation.mutate({ agreedPrice: Number(editForm.agreedPrice), agreementTargetDate: editForm.agreementTargetDate, registrationTargetDate: editForm.registrationTargetDate, nextAction: editForm.nextAction, notificationsEnabled: editForm.notificationsEnabled })} disabled={locked || updateJourneyMutation.isPending}>{locked ? 'Journey locked' : updateJourneyMutation.isPending ? 'Saving...' : 'Save workspace details'}</button></div>
            <div className="purchase-start-grid">
              <label className="hero-field"><span>Agreed price</span><input type="number" value={editForm.agreedPrice} onChange={(event) => setEditForm((current) => ({ ...current, agreedPrice: event.target.value }))} disabled={locked} /></label>
              <label className="hero-field"><span>Agreement target</span><input type="date" value={editForm.agreementTargetDate} onChange={(event) => setEditForm((current) => ({ ...current, agreementTargetDate: event.target.value }))} disabled={locked} /></label>
              <label className="hero-field"><span>Registration target</span><input type="date" value={editForm.registrationTargetDate} onChange={(event) => setEditForm((current) => ({ ...current, registrationTargetDate: event.target.value }))} disabled={locked} /></label>
              <label className="hero-field purchase-start-wide"><span>Next action</span><textarea value={editForm.nextAction} onChange={(event) => setEditForm((current) => ({ ...current, nextAction: event.target.value }))} disabled={locked} /></label>
            </div>
            <label className="purchase-toggle"><input type="checkbox" checked={editForm.notificationsEnabled} onChange={(event) => setEditForm((current) => ({ ...current, notificationsEnabled: event.target.checked }))} disabled={locked} /><span>Keep buyer milestone reminders active</span></label>
          </section>

          <section className="section"><div className="section-heading"><div><span className="section-kicker">Journey stages</span><h2 className="section-title">Guide the buyer from decision to registered ownership</h2></div></div><div className="purchase-stage-grid">{STAGES.map((stage) => <button key={stage} type="button" className={`purchase-stage-card ${journey.stage === stage ? 'active' : ''} ${STAGES.indexOf(stage) < STAGES.indexOf(journey.stage) ? 'done' : ''}`} onClick={() => updateJourneyMutation.mutate({ stage })} disabled={locked || updateJourneyMutation.isPending}><span>{formatLabel(stage)}</span><strong>{journey.stage === stage ? 'Current' : STAGES.indexOf(stage) < STAGES.indexOf(journey.stage) ? 'Done' : 'Pending'}</strong></button>)}</div></section>

          <section className="section purchase-grid-section"><div className="purchase-grid">
            <article className="purchase-panel"><div className="detail-panel-heading"><div><span className="section-kicker">Documents</span><h3>Agreement and registration documents</h3></div><strong className="purchase-counter">{docsReady}/{journey.documents.length} ready</strong></div><div className="purchase-checklist">{journey.documents.map((item) => <div key={item.key} className="purchase-check-item"><div><strong>{item.label}</strong><p>{item.description}</p><div className="purchase-check-meta"><span>{item.owner}</span><span>{item.updatedAt ? `Updated ${formatDateTime(item.updatedAt)}` : item.required ? 'Required' : 'Optional'}</span></div></div><div className="purchase-check-actions">{['PENDING', 'IN_PROGRESS', 'READY'].map((status) => <button key={status} type="button" className={item.status === status ? 'active' : ''} onClick={() => checklistMutation.mutate({ type: 'document', key: item.key, status })} disabled={locked || checklistMutation.isPending}>{formatLabel(status)}</button>)}</div></div>)}</div></article>
            <article className="purchase-panel"><div className="detail-panel-heading"><div><span className="section-kicker">Legal flow</span><h3>Legal verification and closure tasks</h3></div><strong className="purchase-counter">{legalReady}/{journey.legalTasks.length} ready</strong></div><div className="purchase-checklist">{journey.legalTasks.map((item) => <div key={item.key} className="purchase-check-item"><div><strong>{item.label}</strong><p>{item.description}</p><div className="purchase-check-meta"><span>{item.owner}</span><span>{item.updatedAt ? `Updated ${formatDateTime(item.updatedAt)}` : item.required ? 'Required' : 'Optional'}</span></div></div><div className="purchase-check-actions">{['PENDING', 'IN_PROGRESS', 'READY'].map((status) => <button key={status} type="button" className={item.status === status ? 'active' : ''} onClick={() => checklistMutation.mutate({ type: 'legal', key: item.key, status })} disabled={locked || checklistMutation.isPending}>{formatLabel(status)}</button>)}</div></div>)}</div></article>
          </div></section>

          <section className="section"><div className="section-heading"><div><span className="section-kicker">Milestone payments</span><h2 className="section-title">Track the 25% payment schedule and notify the buyer about the next due step</h2></div></div><div className="purchase-milestone-grid">{journey.milestones.map((milestone) => <article key={milestone.key} className="purchase-milestone-card"><span className={`purchase-milestone-status status-${milestone.status.toLowerCase()}`}>{formatLabel(milestone.status)}</span><h3>{milestone.label}</h3><p>{milestone.description}</p><div className="purchase-milestone-meta"><strong>{formatPrice(milestone.amount)}</strong><span>{milestone.dueLabel}</span></div><div className="purchase-inline-note"><span>Due: {formatDate(milestone.dueDate)}</span><span>Reminders: {milestone.reminderCount || 0}</span></div>{milestone.paidAt && <p className="purchase-muted">Paid on {formatDateTime(milestone.paidAt)}</p>}{milestone.lastReminderAt && milestone.status !== 'PAID' && <p className="purchase-muted">Last reminder sent on {formatDateTime(milestone.lastReminderAt)}</p>}<div className="purchase-milestone-actions"><button type="button" className="btn-primary" onClick={() => milestoneMutation.mutate({ key: milestone.key, status: 'PAID' })} disabled={locked || milestone.status === 'PAID' || milestoneMutation.isPending}>{milestone.status === 'PAID' ? 'Paid' : 'Record as paid'}</button><button type="button" className="btn-secondary" onClick={() => milestoneMutation.mutate({ key: milestone.key, status: 'PENDING' })} disabled={locked || milestone.status === 'PENDING' || milestoneMutation.isPending}>Reset to pending</button><button type="button" className="btn-secondary" onClick={() => reminderMutation.mutate(milestone.key)} disabled={locked || !journey.notificationsEnabled || milestone.status === 'PAID' || reminderMutation.isPending}>{journey.notificationsEnabled ? 'Send reminder' : 'Notifications paused'}</button></div></article>)}</div></section>

          <section className="section purchase-registration-panel">
            <div className="purchase-registration-copy"><span className="section-kicker">Registration readiness</span><h2 className="section-title">Close the deal only when the key prerequisites are done</h2><p>{journey.nextAction}</p><div className="purchase-pill-list"><span className={`purchase-pill ${allDocumentsReady ? 'is-complete' : ''}`}>Documents {allDocumentsReady ? 'ready' : 'pending'}</span><span className={`purchase-pill ${allLegalReady ? 'is-complete' : ''}`}>Legal {allLegalReady ? 'ready' : 'pending'}</span><span className={`purchase-pill ${allMilestonesPaid ? 'is-complete' : ''}`}>Payments {allMilestonesPaid ? 'ready' : 'pending'}</span></div></div>
            <div className="purchase-registration-card"><div><label>Agreement target</label><strong>{formatDate(journey.agreementTargetDate)}</strong></div><div><label>Registration target</label><strong>{formatDate(journey.registrationTargetDate)}</strong></div><div><label>Notifications</label><strong>{journey.notificationsEnabled ? 'Enabled' : 'Paused'}</strong></div><div><label>Journey status</label><strong>{locked && journey.completedAt ? `Completed on ${formatDateTime(journey.completedAt)}` : formatLabel(journey.status)}</strong></div><button type="button" className="btn-primary" onClick={() => completeMutation.mutate()} disabled={!canComplete || completeMutation.isPending}>{locked ? 'Registration completed' : completeMutation.isPending ? 'Closing workflow...' : 'Mark registration complete'}</button>{!canComplete && !locked && <p className="purchase-muted">Finish required documents, legal steps and all four payment milestones before closing.</p>}</div>
          </section>
        </>
      )}
    </div>
  );
}
