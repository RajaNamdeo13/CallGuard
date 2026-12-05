export type CallSummary={callId:string;status:string;events:number;violations:number;duration:string;complianceScore:number}
export type PolicyConfig={policyId:string;name:string;enabled:boolean;severity:string;parameters:Record<string,unknown>;description:string}
export type CallEvent={eventId:string;callId:string;sequenceNumber:number;timestamp:string;type:string;speaker:string;payload:Record<string,unknown>}
export type Violation={violationId:string;callId:string;policyId:string;severity:string;message:string;triggerEventId:string;relatedEventIds:string[];expected:string;observed:string;remediation:string;detectedAt:string}
export type Summary={callsEvaluated:number;complianceRate:number;violations:number;eventsPerSecond:number;p50LatencyMs:number;p99LatencyMs:number;activeLiveCalls:number}
const API_BASE=import.meta.env.VITE_API_BASE||'/api'
async function request<T>(path:string, init?:RequestInit):Promise<T>{const response=await fetch(`${API_BASE}${path}`,{headers:{'Content-Type':'application/json',...(init?.headers||{})},...init});if(!response.ok)throw new Error(`CallGuard API ${response.status}`);return response.json() as Promise<T>}
export const api={
  summary:()=>request<Summary>('/dashboard/summary'), health:()=>request<Record<string,unknown>>('/health'), calls:()=>request<CallSummary[]>('/calls'), events:(callId:string)=>request<CallEvent[]>(`/calls/${encodeURIComponent(callId)}/events`), policies:()=>request<PolicyConfig[]>('/policies'), violations:()=>request<Violation[]>('/violations'),
  updatePolicy:(policyId:string,body:PolicyConfig)=>request<PolicyConfig>(`/policies/${policyId}`,{method:'PUT',body:JSON.stringify(body)}), generate:(count:number)=>request<Record<string,unknown>>('/generate-traces',{method:'POST',body:JSON.stringify({count,seed:481516,faultRate:.12})}), benchmark:()=>request<Record<string,unknown>>('/benchmarks/run',{method:'POST'}), finish:(callId:string)=>request<Record<string,unknown>>(`/calls/${callId}/finish`,{method:'POST'}),
  stream:(onEvent:(event:MessageEvent)=>void)=>{const source=new EventSource(`${API_BASE}/stream`);source.addEventListener('event',onEvent);return source}
}
export const apiBase=API_BASE
