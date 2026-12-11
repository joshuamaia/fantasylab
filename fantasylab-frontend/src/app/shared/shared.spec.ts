import { TestBed } from '@angular/core/testing';
import { Club, PositionMap } from '../core/models';
import { CrestComponent } from './crest.component';
import { PitchComponent, PitchPlayer } from './pitch.component';
import { VariationComponent } from './ui.components';

const CLUB: Club = {
  id: 1, name: 'Real Cascata', shortName: 'RCA', city: 'Cascata', primaryColor: '#1d4ed8', secondaryColor: '#ffffff',
  crestPattern: 'hoops'
};

function player(id: number, position: PitchPlayer['position'], captain = false): PitchPlayer {
  return { id, name: `Player ${id}`, club: CLUB, position, avatarSeed: id, price: 5, captain };
}

describe('Shared components', () => {
  it('renders an original crest with the club acronym and pattern', () => {
    const fixture = TestBed.createComponent(CrestComponent);
    fixture.componentRef.setInput('club', CLUB);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector('text')?.textContent?.trim()).toBe('RCA');
    expect(element.querySelectorAll('rect').length).toBeGreaterThan(3);
  });

  it('lays the pitch out by formation with empty slots for missing players', () => {
    const fixture = TestBed.createComponent(PitchComponent);
    const slots: PositionMap = { GOALKEEPER: 1, FULLBACK: 2, DEFENDER: 2, MIDFIELDER: 3, FORWARD: 3 };
    fixture.componentRef.setInput('slots', slots);
    fixture.componentRef.setInput('players', [player(1, 'GOALKEEPER', true), player(2, 'FORWARD'), player(3, 'DEFENDER')]);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelectorAll('.slot').length).toBe(11);
    expect(element.querySelectorAll('.slot.filled').length).toBe(3);
    expect(element.querySelectorAll('.slot.empty').length).toBe(8);
    expect(element.querySelectorAll('.captain').length).toBe(1);
    const rows = element.querySelectorAll('.row');
    expect(rows.length).toBe(4);
    expect(rows[0].querySelectorAll('.slot').length).toBe(3);
  });

  it('emits the clicked player', () => {
    const fixture = TestBed.createComponent(PitchComponent);
    fixture.componentRef.setInput('slots', { GOALKEEPER: 1 });
    fixture.componentRef.setInput('players', [player(7, 'GOALKEEPER')]);
    fixture.detectChanges();
    let clicked: PitchPlayer | undefined;
    fixture.componentInstance.playerClick.subscribe(p => clicked = p);
    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.slot.filled')?.click();
    expect(clicked?.id).toBe(7);
  });

  it('colours price variations', () => {
    const fixture = TestBed.createComponent(VariationComponent);
    fixture.componentRef.setInput('value', -1.5);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).querySelector('.down')).not.toBeNull();
  });
});
