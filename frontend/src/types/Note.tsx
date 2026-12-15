export interface Note {
    id: number;
    title: string;    
    content: string;
    active: boolean;
    createdAt: string;
    updatedAt: string | null;
}

export interface Page<T> {
    content: T[];
    page: number;
    size: number;
    totalElements: number;
    totalPages: number;
}
