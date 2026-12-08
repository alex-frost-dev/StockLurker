import { Component, inject, OnInit, signal } from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TransactionPosition } from '../../models/transactions.model';
import { TransactionsService } from '../../services/transactions.service';
import { RouterLink } from '@angular/router';
import { MarketsService } from '../../../markets/services/markets.services';
import { Market } from '../../../markets/dtos/markets.dto';
import { AssetTransactionDTO } from '../../dtos/transactions.dto';

@Component({
  selector: 'app-transactions-table',
  standalone: true,
  imports: [CommonModule, CurrencyPipe, DatePipe, RouterLink, ReactiveFormsModule],
  templateUrl: './transactions-table.component.html'
})
export class TransactionsTableComponent implements OnInit {
  private fb = inject(FormBuilder);
  private transactionsService = inject(TransactionsService);
  private marketsService = inject(MarketsService);

  transactions = signal<TransactionPosition[]>([]);
  markets = signal<Market[]>([]);
  lastRefreshed = signal<Date | null>(null);
  isLoading = signal<boolean>(false);
  isDeleting = signal<boolean>(false);
  isSavingEdit = signal<boolean>(false);
  errorMessage = signal<string | null>(null);
  editErrorMessage = signal<string | null>(null);
  transactionToDelete = signal<TransactionPosition | null>(null);
  transactionToEdit = signal<any | null>(null);

  editForm: FormGroup = this.fb.group({
    transactionType: ['BUY', [Validators.required]],
    shares: [0, [Validators.required, Validators.min(0.0001)]],
    price: [0, [Validators.required, Validators.min(0)]],
    market: ['', [Validators.required]],
    tax: [0, [Validators.required, Validators.min(0)]],
    commission: [0, [Validators.required, Validators.min(0)]],
    timestamp: ['', [Validators.required]],
    description: ['']
  });

  ngOnInit(): void {
    this.loadTransactions(false);
    this.loadMarkets();
  }

  private loadMarkets(): void {
    this.marketsService.getAllMarkets().subscribe({
      next: (response) => {
        this.markets.set(response.data ?? []);
      },
      error: (err) => {
        console.error('Failed to load markets:', err);
      }
    });
  }

  loadTransactions(forceRefresh = false): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.transactionsService.getAllTransactions(forceRefresh).subscribe({
      next: (entry) => {
        this.transactions.set(entry.transactions);
        this.lastRefreshed.set(entry.lastRefreshed);
        this.isLoading.set(false);
        console.log('Loaded transactions:', entry.transactions);
      },
      error: (err) => {
        this.errorMessage.set('Failed to load portfolio transactions...');
        this.isLoading.set(false);
        console.error(err);
      }
    });
  }

  trackByIsin(index: number, position: TransactionPosition): string {
    return position.asset.isin;
  }

  onEdit(item: any, event: MouseEvent): void {
    event.stopPropagation();
    this.editErrorMessage.set(null);
    this.transactionToEdit.set(item);

    const ts = item.timestamp ? new Date(item.timestamp) : new Date();
    const localDatetime = new Date(ts.getTime() - ts.getTimezoneOffset() * 60000)
      .toISOString()
      .slice(0, 16);

    this.editForm.reset({
      transactionType: item.transactionType ?? 'BUY',
      shares: item.shares ?? 0,
      price: item.price ?? 0,
      market: item.market ?? '',
      tax: item.tax ?? 0,
      commission: item.commission ?? 0,
      timestamp: localDatetime,
      description: item.asset?.description ?? ''
    });
  }

  closeEditModal(): void {
    if (this.isSavingEdit()) return;
    this.transactionToEdit.set(null);
    this.editErrorMessage.set(null);
  }

  confirmEdit(): void {
    const item = this.transactionToEdit();
    if (!item || this.isSavingEdit()) return;

    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      this.editErrorMessage.set('Please fill out all required fields correctly.');
      return;
    }

    this.isSavingEdit.set(true);
    this.editErrorMessage.set(null);

    const formVal = this.editForm.value;
    const payload: AssetTransactionDTO = {
      id: item.id,
      asset: {
        ...item.asset,
        description: formVal.description
      },
      shares: Number(formVal.shares),
      price: Number(formVal.price),
      tax: Number(formVal.tax),
      commission: Number(formVal.commission),
      timestamp: new Date(formVal.timestamp).toISOString() as any,
      market: formVal.market,
      transactionType: formVal.transactionType
    };

    this.transactionsService.updateTransaction(item.id, payload).subscribe({
      next: () => {
        this.isSavingEdit.set(false);
        this.transactionToEdit.set(null);
        this.loadTransactions(true);
      },
      error: (err) => {
        this.isSavingEdit.set(false);
        this.editErrorMessage.set('ERROR: ' + (err?.error?.data || 'Failed to update transaction...'));
        console.error('Failed to update transaction:', err);
      }
    });
  }

  openDeleteModal(item: TransactionPosition, event: MouseEvent): void {
    event.stopPropagation();
    this.transactionToDelete.set(item);
  }

  closeDeleteModal(): void {
    if (this.isDeleting()) return;
    this.transactionToDelete.set(null);
  }

  confirmDelete(): void {
    const item = this.transactionToDelete() as any;
    if (!item || this.isDeleting()) return;

    this.isDeleting.set(true);
    console.log('Delete position:', item);

    this.transactionsService.deleteTransaction(item.id).subscribe({
      next: (response) => {
        console.log('Transaction deleted successfully:', response);
        this.isDeleting.set(false);
        this.transactionToDelete.set(null);
        this.loadTransactions(true);
      },
      error: (err) => {
        console.error('Failed to delete transaction:', err);
        this.isDeleting.set(false);
        this.transactionToDelete.set(null);
        this.errorMessage.set('Failed to delete transaction...');
      }
    });
  }
}