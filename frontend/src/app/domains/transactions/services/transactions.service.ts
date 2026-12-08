import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map, of, tap } from 'rxjs';
import { TransactionMapper } from '../mappers/transactions.mapper';
import { ApiResponse } from '../../../shared/models/api-response.model';
import { TransactionPosition } from '../models/transactions.model';
import { AddAssetTransactionRequest, AssetTransactionDTO } from '../dtos/transactions.dto';

export interface CachedTransactionsEntry {
  transactions: TransactionPosition[];
  lastRefreshed: Date;
}

@Injectable({
  providedIn: 'root'
})
export class TransactionsService {
  private http = inject(HttpClient);

  private readonly apiUrl = 'http://localhost:8080/api/v1/transaction';
  private cachedEntry: CachedTransactionsEntry | null = null;

  getAllTransactions(forceRefresh = false): Observable<CachedTransactionsEntry> {
    if (!forceRefresh && this.cachedEntry !== null) {
      return of(this.cachedEntry);
    }

    return this.http.get<ApiResponse<AssetTransactionDTO[]>>(this.apiUrl).pipe(
      map(response => {
        const dtos = response.data ?? [];
        console.log('Fetched DTOs from backend:', dtos);
        const transactions = dtos
          .map(dto => TransactionMapper.toDomain(dto))
          .sort((a, b) => b.timestamp.getTime() - a.timestamp.getTime());

        return {
          transactions,
          lastRefreshed: new Date()
        };
      }),
      tap(entry => {
        this.cachedEntry = entry;
      })
    );
  }

  addNewTransaction(transactionDTO: AddAssetTransactionRequest): Observable<ApiResponse<AssetTransactionDTO[]>> {
    return this.http.post<ApiResponse<AssetTransactionDTO[]>>(this.apiUrl, transactionDTO);
  }

  updateTransaction(transactionId: string, dto: AssetTransactionDTO): Observable<ApiResponse<AssetTransactionDTO>> {
  return this.http.put<ApiResponse<AssetTransactionDTO>>(`${this.apiUrl}/${transactionId}`, dto).pipe(
    tap(() => {
      this.cachedEntry = null;
    })
  );
}

  deleteTransaction(transactionId: string): Observable<ApiResponse<string>> {
    return this.http.delete<ApiResponse<string>>(`${this.apiUrl}/${transactionId}`);
  }
}