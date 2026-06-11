import { FileHandle } from "./file-handle.model";

export interface MovieTicket {
    ticketId?: number; // Optional for new tickets
    filmId?: number; // Set by API for showtime list / edit navigation
    movieName: string;
    genre: string;
    director: string;
    actors: string;
    language: string;
    description: string;
    duration?: string; // e.g. "2h 10m"
    actualPrice: number;
    discountedPrice: number;
    showTime?: string; // ISO string format (e.g., "2025-03-22T14:30:00")
    salle?: { salleId: number; salleName: string; totalSeats: number; branch?: { branchId: number; branchName: string; address?: string } }; // Salle object with branch
    moviePoster: FileHandle[];
}