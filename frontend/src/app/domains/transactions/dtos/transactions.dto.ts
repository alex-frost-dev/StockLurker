import { AssetDTO } from "../../asset/dtos/asset.dto";
import { TransactionType } from "../models/transactions.model";

export interface AssetTransactionDTO {
  id: string;
  asset: AssetDTO;
  shares: number;
  price: number;
  tax: number;
  commission: number;
  timestamp: string;
  market: string;
  transactionType: TransactionType;
}

export interface AddAssetTransactionRequest {
  position: AssetTransactionDTO;
}

