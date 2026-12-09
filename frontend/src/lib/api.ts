const API = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080/api/v1";
export type Monitor = {id:string;name:string;url:string;intervalSeconds:number;active:boolean;status:"UP"|"DOWN"|"PENDING";responseTimeMs:number;lastCheckedAt:string};
export type Overview = {totalMonitors:number;upMonitors:number;downMonitors:number;openIncidents:number;uptime24h:number;averageResponseTimeMs:number;checks24h:number};
export async function request<T>(path:string, token?:string, init:RequestInit={}):Promise<T>{
 const response=await fetch(`${API}${path}`,{...init,headers:{"Content-Type":"application/json",...(token?{Authorization:`Bearer ${token}`}:{ }),...init.headers},cache:"no-store"});
 if(!response.ok){const body=await response.json().catch(()=>({message:"Request failed"}));throw new Error(body.message??`HTTP ${response.status}`);}
 if(response.status===204) return undefined as T; return response.json();
}

export type TrendPoint = {monitorName:string;status:"UP"|"DOWN";responseTimeMs:number;checkedAt:string};

export type IncidentPoint = {monitorName:string;startedAt:string;resolvedAt:string|null;cause:string|null};
